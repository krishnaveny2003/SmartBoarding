import React from 'react';
import { AlertTriangle, RotateCcw, Home } from 'lucide-react';

export class ErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false, error: null, errorInfo: null };
  }

  static getDerivedStateFromError(error) {
    return { hasError: true, error };
  }

  componentDidCatch(error, errorInfo) {
    console.error('[StayHuB Error Boundary caught an error]:', error, errorInfo);
    this.setState({ errorInfo });
  }

  handleReset = () => {
    this.setState({ hasError: false, error: null, errorInfo: null });
    window.location.reload();
  };

  render() {
    if (this.state.hasError) {
      return (
        <div className="min-h-[50vh] flex items-center justify-center p-6 bg-[#F8EADC]">
          <div className="max-w-md w-full bg-white rounded-3xl p-8 border border-[#E8D8C5] shadow-lg text-center space-y-4">
            <div className="w-14 h-14 rounded-2xl bg-rose-50 text-rose-600 flex items-center justify-center mx-auto">
              <AlertTriangle className="w-7 h-7" />
            </div>

            <div>
              <h2 className="text-xl font-extrabold text-[#09251C]">Something went wrong</h2>
              <p className="text-xs text-[#647168] mt-1 leading-relaxed">
                An unexpected error occurred while loading this view. You can reload the page or return to the main portal.
              </p>
            </div>

            {this.state.error && (
              <div className="p-3 bg-rose-50/70 border border-rose-200 rounded-xl text-left font-mono text-[11px] text-rose-800 break-words max-h-32 overflow-y-auto">
                {this.state.error.message || String(this.state.error)}
              </div>
            )}

            <div className="flex items-center gap-3 pt-2">
              <button
                type="button"
                onClick={this.handleReset}
                className="flex-1 py-2.5 px-4 rounded-xl bg-[#09251C] text-white text-xs font-bold hover:bg-[#061913] transition-colors flex items-center justify-center gap-2 cursor-pointer shadow-xs"
              >
                <RotateCcw className="w-3.5 h-3.5 text-[#A55704]" />
                <span>Reload Page</span>
              </button>
              <a
                href="/"
                className="py-2.5 px-4 rounded-xl border border-[#E8D8C5] text-[#09251C] text-xs font-bold hover:bg-gray-50 transition-colors flex items-center justify-center gap-1.5"
              >
                <Home className="w-3.5 h-3.5 text-[#647168]" />
                <span>Home</span>
              </a>
            </div>
          </div>
        </div>
      );
    }

    return this.props.children;
  }
}

export default ErrorBoundary;
