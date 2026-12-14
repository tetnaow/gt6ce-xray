import socket, struct, sys

HOST, PORT, PASS = "127.0.0.1", 25575, "xray"

def _send(sock, req_id, ptype, body):
    payload = struct.pack("<ii", req_id, ptype) + body.encode("utf-8") + b"\x00\x00"
    sock.sendall(struct.pack("<i", len(payload)) + payload)

def _recv(sock):
    raw = sock.recv(4)
    if len(raw) < 4:
        return None
    (length,) = struct.unpack("<i", raw)
    data = b""
    while len(data) < length:
        chunk = sock.recv(length - len(data))
        if not chunk:
            break
        data += chunk
    req_id, ptype = struct.unpack("<ii", data[:8])
    return req_id, ptype, data[8:-2].decode("utf-8", "replace")

def run(cmd):
    s = socket.create_connection((HOST, PORT), timeout=10)
    _send(s, 1, 3, PASS)
    _recv(s)
    _send(s, 2, 2, cmd)
    r = _recv(s)
    s.close()
    return r[2] if r else ""

if __name__ == "__main__":
    print(run(" ".join(sys.argv[1:])))