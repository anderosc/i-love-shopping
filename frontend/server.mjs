import fs from 'node:fs'
import http from 'node:http'
import https from 'node:https'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const __filename = fileURLToPath(import.meta.url)
const __dirname = path.dirname(__filename)
const distDir = path.join(__dirname, 'dist')
const port = Number(process.env.FRONTEND_PORT || 5173)
const useHttps = process.env.FRONTEND_HTTPS === 'true'
const proxyTarget = new URL(process.env.FRONTEND_PROXY_TARGET || 'https://backend:8443')
const proxiedPrefixes = ['/api/', '/auth/', '/oauth2/', '/login/oauth2/', '/2fa/', '/forgotpassword/']

const mimeTypes = new Map([
  ['.html', 'text/html; charset=utf-8'],
  ['.js', 'application/javascript; charset=utf-8'],
  ['.css', 'text/css; charset=utf-8'],
  ['.json', 'application/json; charset=utf-8'],
  ['.png', 'image/png'],
  ['.jpg', 'image/jpeg'],
  ['.jpeg', 'image/jpeg'],
  ['.svg', 'image/svg+xml'],
  ['.ico', 'image/x-icon'],
  ['.webp', 'image/webp'],
  ['.woff', 'font/woff'],
  ['.woff2', 'font/woff2'],
  ['.ttf', 'font/ttf'],
])

function sendFile(response, filePath) {
  const extension = path.extname(filePath).toLowerCase()
  response.writeHead(200, {
    'Content-Type': mimeTypes.get(extension) || 'application/octet-stream',
    'Cache-Control': extension === '.html' ? 'no-cache' : 'public, max-age=31536000, immutable',
  })
  fs.createReadStream(filePath).pipe(response)
}

function resolveFile(requestUrl) {
  const pathname = decodeURIComponent(new URL(requestUrl, 'https://localhost').pathname)
  const requestedPath = pathname === '/' ? '/index.html' : pathname
  const absolutePath = path.resolve(distDir, `.${requestedPath}`)
  if (!absolutePath.startsWith(distDir)) {
    return null
  }
  if (fs.existsSync(absolutePath) && fs.statSync(absolutePath).isFile()) {
    return absolutePath
  }
  return path.join(distDir, 'index.html')
}

function shouldProxy(requestUrl) {
  const pathname = new URL(requestUrl, 'https://localhost').pathname
  return proxiedPrefixes.some((prefix) => pathname === prefix.slice(0, -1) || pathname.startsWith(prefix))
}

function proxyRequest(request, response) {
  const headers = { ...request.headers, host: proxyTarget.host }
  delete headers['content-length']

  const requestOptions = {
    protocol: proxyTarget.protocol,
    hostname: proxyTarget.hostname,
    port: proxyTarget.port,
    method: request.method,
    path: request.url,
    headers,
    rejectUnauthorized: false,
    servername: 'localhost',
  }

  const client = proxyTarget.protocol === 'https:' ? https : http
  const proxy = client.request(requestOptions, (proxyResponse) => {
    const responseHeaders = { ...proxyResponse.headers }
    const location = responseHeaders.location
    if (typeof location === 'string' && location.startsWith(proxyTarget.origin)) {
      responseHeaders.location = location.replace(proxyTarget.origin, `https://localhost:${port}`)
    }

    response.writeHead(proxyResponse.statusCode || 502, responseHeaders)
    proxyResponse.pipe(response)
  })

  proxy.on('error', (error) => {
    response.writeHead(502, { 'Content-Type': 'text/plain; charset=utf-8' })
    response.end(`Proxy request failed: ${error.message}`)
  })

  request.pipe(proxy)
}

const requestHandler = (request, response) => {
  if (shouldProxy(request.url || '/')) {
    proxyRequest(request, response)
    return
  }

  const filePath = resolveFile(request.url || '/')
  if (!filePath) {
    response.writeHead(403, { 'Content-Type': 'text/plain; charset=utf-8' })
    response.end('Forbidden')
    return
  }
  sendFile(response, filePath)
}

const server = useHttps
  ? https.createServer(
      {
        pfx: fs.readFileSync(process.env.FRONTEND_TLS_PFX_PATH || '/run/tls/localhost.pfx'),
        passphrase: process.env.FRONTEND_TLS_PFX_PASSPHRASE || '',
      },
      requestHandler,
    )
  : http.createServer(requestHandler)

server.listen(port, '0.0.0.0', () => {
  const protocol = useHttps ? 'https' : 'http'
  console.log(`Frontend listening on ${protocol}://0.0.0.0:${port}`)
})
