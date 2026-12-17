import http.client
import json
import threading
import unittest

from server import AguiServer, STOP_PROMPT, STOPPED_MARKER


class FixtureTest(unittest.TestCase):
    def setUp(self):
        self.server = AguiServer(("127.0.0.1", 0), run_timeout=0.3)
        self.worker = threading.Thread(target=self.server.serve_forever)
        self.worker.start()

    def tearDown(self):
        self.server.shutdown()
        self.server.server_close()
        self.worker.join()

    def connect(self):
        return http.client.HTTPConnection("127.0.0.1", self.server.server_port, timeout=2)

    def chat(self, prompt):
        client = self.connect()
        client.request("POST", "/agui", json.dumps({"threadId": "thread", "runId": "run", "messages": [{"role": "user", "content": prompt}]}), {"Content-Type": "application/json"})
        response = client.getresponse()
        self.assertEqual(200, response.status)
        return client, response

    def test_normal_chat_finishes(self):
        client, response = self.chat("hello")
        try:
            data = response.read().decode()
            self.assertIn("RUN_FINISHED", data)
            self.assertNotIn(STOPPED_MARKER, data)
        finally:
            client.close()

    def test_only_stop_causes_the_marker_and_successful_terminal_event(self):
        client, response = self.chat(STOP_PROMPT)
        stop = self.connect()
        try:
            while True:
                line = response.readline()
                self.assertNotEqual(b"", line, "Stream ended before any fixture output")
                if b"TEXT_MESSAGE_CONTENT" in line:
                    break
            stop.request("POST", "/agui/stop", json.dumps({"threadId": "thread", "runId": "run"}), {"Content-Type": "application/json"})
            stopped = stop.getresponse()
            self.assertEqual(200, stopped.status)
            stopped.read()
            data = response.read().decode()
            self.assertIn(STOPPED_MARKER, data)
            self.assertIn("RUN_FINISHED", data)
            self.assertNotIn("RUN_ERROR", data)
        finally:
            client.close()
            stop.close()

    def test_ignoring_stop_never_produces_success(self):
        client, response = self.chat(STOP_PROMPT)
        try:
            data = response.read().decode()
            self.assertIn("Fixture.StopTimeout", data)
            self.assertNotIn(STOPPED_MARKER, data)
            self.assertNotIn("RUN_FINISHED", data)
        finally:
            client.close()

    def test_unknown_run_cannot_be_reported_as_stopped(self):
        client = self.connect()
        try:
            client.request("POST", "/agui/stop", json.dumps({"threadId": "missing", "runId": "missing"}), {"Content-Type": "application/json"})
            response = client.getresponse()
            self.assertEqual(404, response.status)
            response.read()
        finally:
            client.close()


if __name__ == "__main__":
    unittest.main()
