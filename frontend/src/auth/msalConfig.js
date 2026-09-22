export const msalConfig = {
  auth: {
    clientId: "7f032260-9372-4c60-8fd7-5de4139f13f0",
    authority: "https://login.microsoftonline.com/0980eb38-e7b8-4ae9-9ee4-7411c3f8c570",
    redirectUri:
  import.meta.env.VITE_REDIRECT_URI || "http://localhost:5173",
  },
  cache: {
    cacheLocation: "sessionStorage",
    storeAuthStateInCookie: false,
  },
};

export const loginRequest = {
  scopes: [
    "openid",
    "profile",
    "email",
    "api://db628ef0-3d5b-4bbf-bb50-a269a0521ad1/pedidos.read",
    "api://db628ef0-3d5b-4bbf-bb50-a269a0521ad1/pedidos.write",
  ],
};