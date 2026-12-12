import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { api, TOKEN_KEY, type AuthResponse, type User } from "../services/api";

interface AuthState {
  user: User | null;
  organization: string;
  loading: boolean;
  signIn: (r: AuthResponse) => void;
  updateUser: (user: User) => void;
  signOut: () => void;
}

const Ctx = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [organization, setOrganization] = useState("");
  const [loading, setLoading] = useState(!!localStorage.getItem(TOKEN_KEY));

  useEffect(() => {
    if (!localStorage.getItem(TOKEN_KEY)) return;
    api.me()
      .then((r) => { setUser(r.user); setOrganization(r.organizationName); })
      .catch(() => localStorage.removeItem(TOKEN_KEY))
      .finally(() => setLoading(false));
  }, []);

  const signIn = useCallback((r: AuthResponse) => {
    if (r.token) localStorage.setItem(TOKEN_KEY, r.token);
    setUser(r.user);
    setOrganization(r.organizationName);
  }, []);

  const updateUser = useCallback((nextUser: User) => setUser(nextUser), []);

  const signOut = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY);
    setUser(null);
  }, []);

  const value = useMemo(() => ({ user, organization, loading, signIn, updateUser, signOut }),
    [user, organization, loading, signIn, updateUser, signOut]);
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function useAuth() {
  const c = useContext(Ctx);
  if (!c) throw new Error("useAuth must be used inside AuthProvider");
  return c;
}
