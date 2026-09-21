import fs from 'node:fs'
import path from 'node:path'
import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv, type ServerOptions } from 'vite'

// https://vite.dev/config/
function resolveHttpsConfig(env: Record<string, string>) {
  if (env.VITE_DEV_SERVER_HTTPS !== 'true') {
    return undefined
  }

  const pfxPath = env.VITE_DEV_SERVER_PFX_PATH
  if (!pfxPath) {
    throw new Error('VITE_DEV_SERVER_PFX_PATH must be set when VITE_DEV_SERVER_HTTPS=true')
  }

  const httpsConfig: ServerOptions['https'] = {
    pfx: fs.readFileSync(path.resolve(import.meta.dirname, pfxPath)),
  }

  if (env.VITE_DEV_SERVER_PFX_PASSPHRASE) {
    httpsConfig.passphrase = env.VITE_DEV_SERVER_PFX_PASSPHRASE
  }

  return httpsConfig
}

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const https = resolveHttpsConfig(env)
  const backendTarget = env.VITE_DEV_SERVER_PROXY_TARGET || 'https://localhost:8443'
  const proxyRoutes = ['/api', '/auth', '/oauth2', '/login/oauth2', '/2fa', '/forgotpassword']

  return {
    plugins: [react()],
    server: {
      https,
      proxy: Object.fromEntries(
        proxyRoutes.map((route) => [
          route,
          {
            target: backendTarget,
            changeOrigin: true,
            secure: false,
          },
        ]),
      ),
    },
    preview: {
      https,
    },
  }
})
