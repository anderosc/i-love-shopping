import { Navigate, Route, Routes } from 'react-router-dom'
import { useEffect, useState, type ReactNode } from 'react'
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
import AdminTwoFactorRequiredPage from './pages/admin/AdminTwoFactorRequiredPage.tsx'
import SupportPage from './pages/support/SupportPage.tsx'
import AboutPage from './pages/about/AboutPage.tsx'
import NotFoundPage from './pages/notFound/NotFoundPage.tsx'
import {BulkUploads} from "./pages/admin/bulkuploads/BulkUploads.tsx";
import {Categories} from "./pages/admin/categories/Categories.tsx";
import {DeliveryOptions} from "./pages/admin/deliveryOptions/DeliveryOptions.tsx";
import {OrderStatus} from "./pages/admin/orderStatus/OrderStatus.tsx";
import {ProductImages} from "./pages/admin/productImages/ProductImages.tsx";
import {ProductsOverview} from "./pages/admin/products/ProductsOverview.tsx";
import {Refunds} from "./pages/admin/refunds/Refunds.tsx";
import {Reviews} from "./pages/admin/reviewModeration/Reviews.tsx";
import {UserRoles} from "./pages/admin/userRoles/UserRoles.tsx";
import { getTwoFactorStatus } from './api/userApi'
import { PageTitle } from './utils/pageTitle'

function AdminAccessGate({ children }: { children: ReactNode }) {
  const { isAuthenticated, isAdmin, token } = useAuth()
  const [checking, setChecking] = useState(true)
  const [isTwoFactorEnabled, setIsTwoFactorEnabled] = useState(false)

  useEffect(() => {
    if (!isAuthenticated || !isAdmin || !token) {
      setChecking(false)
      setIsTwoFactorEnabled(false)
      return
    }

    let active = true
    setChecking(true)
    getTwoFactorStatus(token)
      .then((status) => {
        if (!active) return
        setIsTwoFactorEnabled(status.enabled)
      })
      .catch(() => {
        if (active) {
          setIsTwoFactorEnabled(false)
        }
      })
      .finally(() => {
        if (active) {
          setChecking(false)
        }
      })

    return () => {
      active = false
    }
  }, [isAdmin, isAuthenticated, token])

  if (!isAuthenticated || !isAdmin) {
    return <Navigate to="/login" replace />
  }

  if (checking) {
    return <div className="admin-page"><div className="admin-shell"><section className="admin-card"><h1>Checking admin access…</h1></section></div></div>
  }

  if (!isTwoFactorEnabled) {
    return <Navigate to="/admin/2fa-required" replace />
  }

  return <>{children}</>
}

function App() {
  const { isAuthenticated, authReady, isAdmin } = useAuth()

  if (!authReady) {
    return null
  }

  return (
    <div className="app-layout">
        <PageTitle />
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
              element={isAuthenticated ? (isAdmin ? <AdminAccessGate><AdminPage /></AdminAccessGate> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route
              path="/admin/2fa-required"
              element={isAuthenticated ? (isAdmin ? <AdminTwoFactorRequiredPage /> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route
                path="/admin/bulkuploads"
                element={isAuthenticated ? (isAdmin ? <AdminAccessGate><BulkUploads /></AdminAccessGate> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route
                path="/admin/deliveryoptions"
                element={isAuthenticated ? (isAdmin ? <AdminAccessGate><DeliveryOptions /></AdminAccessGate> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route
                path="/admin/products"
                element={isAuthenticated ? (isAdmin ? <AdminAccessGate><ProductsOverview /></AdminAccessGate> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route
                path="/admin/productimages"
                element={isAuthenticated ? (isAdmin ? <AdminAccessGate><ProductImages /></AdminAccessGate> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route
                path="/admin/categories"
                element={isAuthenticated ? (isAdmin ? <AdminAccessGate><Categories /></AdminAccessGate> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route
                path="/admin/refunds"
                element={isAuthenticated ? (isAdmin ? <AdminAccessGate><Refunds /></AdminAccessGate> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route
                path="/admin/orderstatus"
                element={isAuthenticated ? (isAdmin ? <AdminAccessGate><OrderStatus /></AdminAccessGate> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route
                path="/admin/reviewmoderation"
                element={isAuthenticated ? (isAdmin ? <AdminAccessGate><Reviews /></AdminAccessGate> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route
                path="/admin/userroles"
                element={isAuthenticated ? (isAdmin ? <AdminAccessGate><UserRoles /></AdminAccessGate> : <Navigate to="/" replace />) : <Navigate to="/login" replace />}
            />
            <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </div>
  )
}

export default App
