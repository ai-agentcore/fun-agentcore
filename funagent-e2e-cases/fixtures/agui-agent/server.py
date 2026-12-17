"""Deterministic AG-UI fixture. No model, credential, SDK or external network dependency."""

import json
import os
import threading
import time
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

STOP_PROMPT = "__funagent_e2e_wait_for_stop__"
STOPPED_MARKER = "__FUNAGENT_E2E_STOPPED__"


class AguiServer(ThreadingHTTPServer):
    daemon_threads = True

    def __init__(self, address, run_timeout=30):
        super().__init__(address, Handler)
        self.runs = {}
        self.lock = threading.Lock()
        self.run_timeout = run_timeout


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, *_args):
        pass

    def reply(self, status, body):
        data = json.dumps(body).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        if self.path == "/health":
            self.reply(200, {"status": "UP"})
        else:
            self.reply(404, {"message": "Unknown fixture path"})

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        key = (body["threadId"], body["runId"])
        if self.path == "/agui/stop":
            with self.server.lock:
                stopped = self.server.runs.get(key)
                if stopped is not None:
                    stopped.set()
            self.reply(200 if stopped is not None else 404, {"stopped": stopped is not None})
            return
        if self.path != "/agui":
            self.reply(404, {"message": "Unknown fixture path"})
            return
        stopped = threading.Event()
        with self.server.lock:
            self.server.runs[key] = stopped
        self.send_response(200)
        self.send_header("Content-Type", "text/event-stream")
        self.send_header("Connection", "close")
        self.end_headers()
        self.close_connection = True
        message = str(uuid.uuid4())

        def event(kind, **values):
            self.wfile.write(("data: " + json.dumps({"type": kind, **values}) + "\n\n").encode())
            self.wfile.flush()

        try:
            event("RUN_STARTED", threadId=key[0], runId=key[1])
            event("TEXT_MESSAGE_START", messageId=message, role="assistant")
            if body["messages"][-1]["content"] == STOP_PROMPT:
                deadline = time.monotonic() + self.server.run_timeout
                while not stopped.is_set() and time.monotonic() < deadline:
                    event("TEXT_MESSAGE_CONTENT", messageId=message, delta="tick ")
                    stopped.wait(0.1)
                if not stopped.is_set():
                    event("RUN_ERROR", code="Fixture.StopTimeout", message="No stop request reached this active fixture run")
                    return
                event("TEXT_MESSAGE_CONTENT", messageId=message, delta=STOPPED_MARKER)
            else:
                event("TEXT_MESSAGE_CONTENT", messageId=message, delta="Synthetic E2E fixture reply.")
            event("TEXT_MESSAGE_END", messageId=message)
            event("RUN_FINISHED", threadId=key[0], runId=key[1])
        except (BrokenPipeError, ConnectionResetError):
            pass  # The caller cancelled the actual stream; drop only this fixture run.
        finally:
            with self.server.lock:
                self.server.runs.pop(key)


if __name__ == "__main__":
    AguiServer(("0.0.0.0", int(os.environ.get("PORT", "8080")))).serve_forever()
