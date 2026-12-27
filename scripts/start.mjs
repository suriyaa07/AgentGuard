import { spawn } from 'node:child_process'
import { randomBytes } from 'node:crypto'
import { createServer } from 'node:net'
import { setTimeout as delay } from 'node:timers/promises'
import { smokeTest } from './smoke.mjs'

const smoke = process.argv.includes('--smoke')
const java = process.env.JAVA_HOME ? process.env.JAVA_HOME + '/bin/java' : 'java'
const uiPort = 5174
const services = [
  [8101, 'identity-service/target/identity-service.jar'],
  [8102, 'policy-service/target/policy-service.jar'],
  [8103, 'audit-service/target/audit-service.jar'],
  [8100, 'agent-gateway/target/agent-gateway.jar'],
]
const credential = randomBytes(32).toString('hex')
const children = new Set()
let stopping = false

function stop(status) {
  if (stopping) return
  stopping = true
  process.exitCode = status
  for (const child of children) {
    try { process.kill(-child.pid, 'SIGTERM') } catch (error) {
      if (error.code !== 'ESRCH') console.error(error)
    }
  }
}

for (const signal of ['SIGINT', 'SIGTERM']) process.on(signal, () => stop(0))

function start(command, args, cwd, overrides = {}) {
  const child = spawn(command, args, {
    cwd, env: { ...process.env, ...overrides }, stdio: 'inherit', detached: true,
  })
  children.add(child)
  child.on('error', error => { console.error(error.message); stop(1) })
  child.on('exit', code => {
    children.delete(child)
    if (!stopping) {
      console.error(command, 'exited unexpectedly', code)
      stop(1)
    }
  })
}

function assertFree(port) {
  return new Promise((resolve, reject) => {
    const server = createServer()
    server.on('error', () => reject(new Error('Cannot bind 127.0.0.1:' + port)))
    server.listen(port, '127.0.0.1', () => server.close(resolve))
  })
}

async function ready(url) {
  for (let attempt = 0; attempt < 120 && !stopping; attempt++) {
    try {
      const response = await fetch(url, { signal: AbortSignal.timeout(2000) })
      await response.body?.cancel()
      if (response.ok) return
    } catch { /* The process is still starting. */ }
    await delay(500)
  }
  throw new Error('Startup failed at ' + url)
}

try {
  for (const port of [uiPort, ...services.map(([port]) => port)]) await assertFree(port)
  for (const [port, jar] of services) {
    const env = {}
    if (port === 8101 || port === 8100) env.AGENTGUARD_DEMO_KEY = credential
    if (smoke && port === 8103) env.AGENTGUARD_AUDIT_URL = 'jdbc:h2:mem:smoke'
    start(java, ['-Xmx256m', '-jar', jar], 'backend', env)
  }
  await Promise.all(services.map(([port]) => ready('http://127.0.0.1:' + port + '/actuator/health')))
  start('npm', ['run', smoke ? 'start' : 'dev'], 'frontend')
  const origin = 'http://127.0.0.1:' + uiPort
  await ready(origin)
  console.log('AgentGuard ready at ' + origin)
  if (smoke) {
    await smokeTest(origin)
    console.log('AgentGuard smoke test passed')
    stop(0)
  }
} catch (error) {
  if (!stopping) console.error(error)
  stop(1)
}
