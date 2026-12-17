import React from "react";
import * as ReactDOMClient from "react-dom/client";
import App from "./App";
import "./styles/index.css";

const root = ReactDOMClient.createRoot(
  document.getElementById("root") as HTMLElement,
);

root.render(<App />);
