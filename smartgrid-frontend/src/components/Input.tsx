import React from 'react';
import './Input.css';

export interface InputProps extends React.InputHTMLAttributes<HTMLInputElement> {
  label?: string;
  error?: string;
  hint?: string;
  icon?: React.ReactNode;
}

export const Input: React.FC<InputProps> = ({
  label,
  error,
  hint,
  icon,
  className = '',
  id,
  ...props
}) => {
  const inputId = id || (label ? label.toLowerCase().replace(/\s+/g, '-') : undefined);

  return (
    <div className={`cute-field ${error ? 'cute-field--error' : ''} ${className}`}>
      {label && (
        <label htmlFor={inputId} className="cute-field__label">
          {label}
        </label>
      )}
      <div className="cute-field__control">
        {icon && <span className="cute-field__icon">{icon}</span>}
        <input
          id={inputId}
          className={`cute-input ${icon ? 'cute-input--with-icon' : ''}`}
          {...props}
        />
      </div>
      {error && <p className="cute-field__error">⚠️ {error}</p>}
      {hint && !error && <p className="cute-field__hint">{hint}</p>}
    </div>
  );
};
