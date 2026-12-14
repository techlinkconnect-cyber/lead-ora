import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { api, TOKEN_KEY, type AuthResponse, type User } from "../services/api";

interface AuthState {
  user: User | null;
  organization: string;
  platformAdmin: boolean;
  loading: boolean;
  signIn: (r: AuthResponse) => void;
  updateUser: (user: User) => void;
  updateOrganization: (name: string) => void;
  signOut: () => void;
}

const Ctx = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [organization, setOrganization] = useState("");
  const [platformAdmin, setPlatformAdmin] = useState(false);
  const [loading, setLoading] = useState(!!localStorage.getItem(TOKEN_KEY));

  useEffect(() => {
    if (!localStorage.getItem(TOKEN_KEY)) return;
    api.me()
      .then((r) => { setUser(r.user); setOrganization(r.organizationName); setPlatformAdmin(r.platformAdmin); })
      .catch(() => localStorage.removeItem(TOKEN_KEY))
      .finally(() => setLoading(false));
  }, []);

  const signIn = useCallback((r: AuthResponse) => {
    if (r.token) localStorage.setItem(TOKEN_KEY, r.token);
    setUser(r.user);
    setOrganization(r.organizationName);
    setPlatformAdmin(r.platformAdmin);
  }, []);

  const updateUser = useCallback((nextUser: User) => setUser(nextUser), []);
  const updateOrganization = useCallback((name: string) => setOrganization(name), []);

  const signOut = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY);
    setUser(null);
    setOrganization("");
    setPlatformAdmin(false);
  }, []);

  const value = useMemo(() => ({ user, organization, platformAdmin, loading, signIn, updateUser, updateOrganization, signOut }),
    [user, organization, platformAdmin, loading, signIn, updateUser, updateOrganization, signOut]);
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function useAuth() {
  const c = useContext(Ctx);
  if (!c) throw new Error("useAuth must be used inside AuthProvider");
  return c;
}
