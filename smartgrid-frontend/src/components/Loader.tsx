import React from 'react';
import { Sparkles } from 'lucide-react';
import './Loader.css';

export interface LoaderProps {
  message?: string;
  size?: 'sm' | 'md' | 'lg';
}

export const Loader: React.FC<LoaderProps> = ({
  message = 'Loading grid telemetry...',
  size = 'md',
}) => {
  return (
    <div className={`cute-loader cute-loader--${size}`}>
      <div className="cute-loader__sparkle-ring">
        <Sparkles className="cute-loader__icon" size={size === 'lg' ? 32 : size === 'sm' ? 18 : 24} />
      </div>
      {message && <p className="cute-loader__text">{message}</p>}
    </div>
  );
};
