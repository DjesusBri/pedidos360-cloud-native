export const msalConfig = {
  auth: {
    clientId: "7f032260-9372-4c60-8fd7-5de4139f13f0",
    authority: "https://login.microsoftonline.com/0980eb38-e7b8-4ae9-9ee4-7411c3f8c570",
    redirectUri: "http://localhost:5173",
  },
  cache: {
    cacheLocation: "sessionStorage",
    storeAuthStateInCookie: false,
  },
};

export const loginRequest = {
  scopes: ["openid", "profile", "email"],
};