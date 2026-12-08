import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { FiLayers, FiAlertTriangle } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import Loader from '../../components/Loader/Loader';
import FieldError from '../../components/common/FieldError';
import { isEmail, isTrimmedRequired, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';

export const Login = () => {
  const { login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (submitting) return;
    setFieldErrors({});
    if (!isTrimmedRequired(username) || !isTrimmedRequired(password)) {
      setError('Please fill in all fields.');
      return;
    }
    if (!isEmail(username)) {
      setFieldErrors({ email: 'Enter a valid email address.' });
      setError('Check the highlighted field.');
      return;
    }

    setSubmitting(true);
    setError('');

    try {
      await login(username, password);
      showToast('Logged in successfully!', 'success');
      navigate('/dashboard');
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setFieldErrors(mapped);
      setError(Object.keys(mapped).length ? 'Check the highlighted fields.' : getApiErrorMessage(err, 'Invalid username or password.'));
      showToast('Login failed. Please check credentials.', 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-page">
      {submitting && <Loader overlay={true} />}
      
      <div className="login-card">
        <div className="login-logo">
          <FiLayers />
        </div>
        <h2 className="login-title">Grand Enterprise</h2>
        <p className="login-subtitle">Hotel Management System Portal</p>
        
        {error && (
          <div className="login-error">
            <FiAlertTriangle />
            <span>{error}</span>
          </div>
        )}
        
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label" htmlFor="username">Email Address</label>
            <input 
              type="email" 
              id="username" 
              className="form-control" 
              placeholder="Enter your email"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              required
            />
            <FieldError id="login-email-error" message={fieldErrors.email || fieldErrors.username} />
          </div>
          
          <div className="form-group" style={{ marginBottom: '1.75rem' }}>
            <label className="form-label" htmlFor="password">Password</label>
            <input 
              type="password" 
              id="password" 
              className="form-control" 
              placeholder="••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </div>
          
          <button 
            type="submit" 
            className="btn btn-primary" 
            style={{ width: '100%', padding: '0.75rem', fontSize: '0.95rem' }}
            disabled={submitting}
          >
            Sign In to Dashboard
          </button>
        </form>
      </div>
    </div>
  );
};

export default Login;
