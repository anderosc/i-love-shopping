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

  return {
    plugins: [react()],
    server: {
      https,
    },
    preview: {
      https,
    },
  }
})
