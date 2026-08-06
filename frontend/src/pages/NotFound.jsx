import { Link } from 'react-router-dom';
import { CheckCircle2 } from 'lucide-react';

const NotFound = () => (
  <div className="min-h-screen flex flex-col items-center justify-center bg-slate-50 px-4 text-center">
    <div className="w-14 h-14 rounded-xl bg-primary-600 flex items-center justify-center mb-4">
      <CheckCircle2 className="text-white" size={28} />
    </div>
    <h1 className="text-5xl font-bold text-slate-800">404</h1>
    <p className="text-slate-500 mt-2 mb-6">The page you're looking for doesn't exist.</p>
    <Link to="/dashboard" className="btn-primary">
      Back to Dashboard
    </Link>
  </div>
);

export default NotFound;
