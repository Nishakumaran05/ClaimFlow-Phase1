import { createElement } from "react";
import { BrowserRouter, Routes, Route } from "react-router-dom";

import Login from "./pages/login";
import Claims from "./pages/Claims";

function App() {
  return createElement(
    BrowserRouter,
    null,
    createElement(
      Routes,
      null,
      createElement(Route, { path: "/", element: createElement(Login) }),
      createElement(Route, { path: "/claims", element: createElement(Claims) }),
    ),
  );
}

export default App;