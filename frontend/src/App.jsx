import {
  AuthenticatedTemplate,
  UnauthenticatedTemplate,
} from "@azure/msal-react";

import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
} from "react-router-dom";

import Login from "./pages/Login/Login";
import Dashboard from "./pages/dashboard/Dashboard";
import Productos from "./pages/productos/Productos";
import Pedidos from "./pages/pedidos/Pedidos";
import Catalogo from "./pages/catalogo/Catalogo";
import Audit from "./pages/analytics/Audit";
import Reports from "./pages/analytics/Reports";

import RoleRoute from "./auth/RoleRoute";

function App() {
  return (
    <>
      <AuthenticatedTemplate>
        <BrowserRouter>
          <Routes>
            <Route path="/audit" element={<RoleRoute allowedRoles={["ADMIN"]}><Audit /></RoleRoute>} />
            <Route path="/reports" element={<RoleRoute allowedRoles={["ADMIN"]}><Reports /></RoleRoute>} />
            <Route
              path="/"
              element={
                <Navigate
                  to="/dashboard"
                  replace
                />
              }
            />

            <Route
              path="/dashboard"
              element={<Dashboard />}
            />

            <Route
              path="/productos"
              element={
                <RoleRoute
                  allowedRoles={[
                    "ADMIN",
                  ]}
                >
                  <Productos />
                </RoleRoute>
              }
            />

            <Route
              path="/catalogo"
              element={
                <RoleRoute
                  allowedRoles={[
                    "ADMIN",
                    "OPERADOR",
                    "CLIENTE",
                  ]}
                >
                  <Catalogo />
                </RoleRoute>
              }
            />

            <Route
              path="/pedidos"
              element={
                <RoleRoute
                  allowedRoles={[
                    "ADMIN",
                    "OPERADOR",
                    "CLIENTE",
                  ]}
                >
                  <Pedidos />
                </RoleRoute>
              }
            />

            <Route
              path="*"
              element={
                <Navigate
                  to="/dashboard"
                  replace
                />
              }
            />
          </Routes>
        </BrowserRouter>
      </AuthenticatedTemplate>

      <UnauthenticatedTemplate>
        <Login />
      </UnauthenticatedTemplate>
    </>
  );
}

export default App;
