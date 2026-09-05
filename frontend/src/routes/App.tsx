import { Navigate, Route, Routes } from 'react-router-dom'
import HomePage from '../pages/home/homepage'
import AuthPage from '../pages/auth/page'
import { useAuth } from '../context/useAuth'
import TopBar from '../components/layout/TopBar'
import '../App.css'
import ForgotPassword from "../pages/forgotPassword/ForgotPassword.tsx";

function App() {
  const { isAuthenticated } = useAuth()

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



      </Routes>
    </div>
  )
}

export default App
