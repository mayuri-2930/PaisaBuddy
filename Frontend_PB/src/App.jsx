import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './contexts/AuthContext';
import { ThemeProvider } from './contexts/ThemeContext';
import Navbar from './components/Navbar';
import Sidebar from './components/Sidebar';
import Footer from './components/Footer';
import AmbientBackground from './components/AmbientBackground';
import Login from './pages/Login.jsx';
import Register from './pages/Register.jsx';
import Dashboard from './pages/Dashboard/Dashboard';
import TransactionPage from './pages/Transactions';
import ReservedPage from './pages/ReservedExpenses';
import InvestmentPage from './pages/Investments';
import ProfilePage from './pages/Profile';

const ProtectedRoute = ({ children }) => {
  const { user } = useAuth();
  return user ? children : <Navigate to="/login" replace />;
};

const AppLayout = ({ children }) => {
  const [sidebarOpen, setSidebarOpen] = React.useState(true);
  return (
    <div className="relative min-h-screen flex flex-col">
      <AmbientBackground />
      <div className="pb-content-layer flex flex-col min-h-screen">
        <Navbar sidebarOpen={sidebarOpen} setSidebarOpen={setSidebarOpen} />
        <div className="flex flex-1">
          <Sidebar sidebarOpen={sidebarOpen} />
          <main className="flex-1 transition-all duration-300 p-4 md:p-6 lg:p-8 overflow-x-auto animate-fade-up">
            {children}
          </main>
        </div>
        <Footer />
      </div>
    </div>
  );
};

function AppRoutes() {
  const { user } = useAuth();
  return (
    <Routes>
      <Route path="/login"    element={!user ? <Login />    : <Navigate to="/" replace />} />
      <Route path="/register" element={!user ? <Register /> : <Navigate to="/" replace />} />
      <Route path="/" element={<ProtectedRoute><AppLayout><Dashboard /></AppLayout></ProtectedRoute>} />
      <Route path="/transactions" element={<ProtectedRoute><AppLayout><TransactionPage /></AppLayout></ProtectedRoute>} />
      <Route path="/reserved" element={<ProtectedRoute><AppLayout><ReservedPage /></AppLayout></ProtectedRoute>} />
      <Route path="/investments" element={<ProtectedRoute><AppLayout><InvestmentPage /></AppLayout></ProtectedRoute>} />
      <Route path="/profile" element={<ProtectedRoute><AppLayout><ProfilePage /></AppLayout></ProtectedRoute>} />
    </Routes>
  );
}

function App() {
  return (
    <Router>
      <ThemeProvider>
        <AuthProvider>
          <AppRoutes />
        </AuthProvider>
      </ThemeProvider>
    </Router>
  );
}

export default App;