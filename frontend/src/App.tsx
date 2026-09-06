import { Navigate, Route, Routes } from 'react-router-dom'
import HomePage from './pages/home/homepage.tsx'
import AuthPage from './pages/auth/page.tsx'
import { useAuth } from './context/useAuth.ts'
import TopBar from './components/layout/TopBar.tsx'
import './App.css'
import ForgotPassword from "./pages/forgotPassword/ForgotPassword.tsx";
import ProfileSettings from "./pages/user/ProfileSettings.tsx";

function App() {
  const { isAuthenticated, authReady } = useAuth()

  if (!authReady) {
    return null
  }

  return (
    <div className="app-layout">
        <TopBar />
        <Routes>
            <Route path="/" element={<HomePage />} />
            <Route
              path="/login"
              element={isAuthenticated ? <Navigate to="/" replace /> : <AuthPage key="login" initialMode="login" />}
            />
            <Route
              path="/signup"
              element={isAuthenticated ? <Navigate to="/" replace /> : <AuthPage key="signup" initialMode="register" />}
            />
            <Route path="/home" element={<Navigate to="/" replace />} />
            <Route path="/logged-in" element={<HomePage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
            <Route path="/forgotpassword" element={isAuthenticated ? <Navigate to="/" replace /> : <ForgotPassword />} />
            <Route path="/profilesettings" element={isAuthenticated ? <ProfileSettings /> : <Navigate to="/login" replace />} />



      </Routes>
    </div>
  )
}

export default App
