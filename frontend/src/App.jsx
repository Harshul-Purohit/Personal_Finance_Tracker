import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import Layout from './components/Layout';
import DashboardWireframe from './pages/DashboardWireframe';
import PlaceholderPage from './pages/PlaceholderPage';

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<Layout />}>
          <Route index element={<DashboardWireframe />} />
          <Route
            path="transactions"
            element={
              <PlaceholderPage
                title="Transactions"
                description="Income and expense management will be implemented in Phases 4 and 5."
              />
            }
          />
          <Route
            path="budgets"
            element={
              <PlaceholderPage
                title="Budgets"
                description="Monthly category budget tracking will be implemented in Phase 8."
              />
            }
          />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
