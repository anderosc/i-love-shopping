import { Navigate, Route, Routes } from 'react-router-dom'
import HomePage from './pages/home/homepage.tsx'
import AuthPage from './pages/auth/page.tsx'
import { useAuth } from './context/useAuth.ts'
import TopBar from './components/layout/TopBar.tsx'
import './App.css'
import ForgotPassword from "./pages/forgotPassword/ForgotPassword.tsx";
import ProfileSettings from "./pages/user/ProfileSettings.tsx";
import ShopPage from "./pages/shop/ShopPage.tsx";
import ProductPage from "./pages/product/ProductPage.tsx";
import ShoppingCart from "./pages/cart/ShoppingCart.tsx";
import Checkout from "./pages/checkout/Checkout.tsx";
import OrdersPage from "./pages/orders/OrdersPage.tsx";
import AdminPage from './pages/admin/AdminPage.tsx'
import SupportPage from './pages/support/SupportPage.tsx'
import AboutPage from './pages/about/AboutPage.tsx'
import NotFoundPage from './pages/notFound/NotFoundPage.tsx'

function App() {
  const { isAuthenticated, authReady, isAdmin } = useAuth()

  if (!authReady) {
    return null
  }

  return (
    <div className="app-layout">
        <TopBar />
        <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/shop" element={<ShopPage />} />
            <Route path="/about" element={<AboutPage />} />
            <Route path="/support" element={<SupportPage />} />
            <Route path="/products/:id" element={<ProductPage />} />
            <Route path="/shop/product/:id" element={<ProductPage />} />
            <Route path="/cart" element={<ShoppingCart />} />
            <Route path="/checkout" element={<Checkout />} />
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
            <Route path="/forgotpassword" element={isAuthenticated ? <Navigate to="/" replace /> : <ForgotPassword />} />
            <Route path="/profilesettings" element={isAuthenticated ? <ProfileSettings /> : <Navigate to="/login" replace />} />
            <Route path="/orders" element={isAuthenticated ? <OrdersPage /> : <Navigate to="/login" replace />} />
            <Route
              path="/admin"
              element={isAuthenticated ? (isAdmin ? <AdminPage /> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </div>
  )
}

export default App
