import { BrowserRouter, Routes, Route } from "react-router-dom";

import Login from "./pages/login";
import Claims from "./pages/Claims";

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<Login />} />
        <Route path="/claims" element={<Claims />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;