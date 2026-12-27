import { dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const frontend = dirname(fileURLToPath(import.meta.url))

export default {
  devIndicators: false,
  poweredByHeader: false,
  turbopack: { root: frontend },
  outputFileTracingRoot: frontend,
  async rewrites() {
    return [{ source: '/api/:path*', destination: 'http://127.0.0.1:8100/api/:path*' }]
  },
}
