import assert from 'node:assert/strict'
import { randomUUID } from 'node:crypto'
import { once } from 'node:events'
import test from 'node:test'

const base = process.env.ARCHIVE_BASE_URL || 'http://127.0.0.1:5173'

test('같은 UUID의 마지막 WebSocket이 닫힐 때 접속 수 감소', async (t) => {
  const signal = AbortSignal.timeout(10_000)
  const options = { signal }
  function connect(visitorId) {
    const url = new URL('/ws/presence', base)
    url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'
    url.searchParams.set('visitorId', visitorId)
    const socket = new WebSocket(url)
    t.after(() => socket.close())
    return socket
  }
  async function nextCount(socket) {
    const [message] = await once(socket, 'message', options)
    const { activeConnections } = JSON.parse(message.data)
    assert.ok(Number.isSafeInteger(activeConnections) && activeConnections > 0)
    return activeConnections
  }

  const observer = connect(randomUUID())
  const baseline = await nextCount(observer)
  const visitor = randomUUID()
  const first = connect(visitor)
  assert.equal(await nextCount(first), baseline + 1)
  const duplicate = connect(visitor)
  assert.equal(await nextCount(duplicate), baseline + 1)

  const afterFirstClose = nextCount(duplicate)
  const closed = once(first, 'close', options)
  first.close()
  const [remaining] = await Promise.all([afterFirstClose, closed])
  assert.equal(remaining, baseline + 1)
  const afterLastClose = nextCount(observer)
  duplicate.close()
  let count = await afterLastClose
  while (count === baseline + 1) {
    count = await nextCount(observer)
  }
  assert.equal(count, baseline)
})
