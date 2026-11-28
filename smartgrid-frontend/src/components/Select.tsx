import React from 'react';
import './Select.css';

export interface SelectOption {
  value: string | number;
  label: string;
}

export interface SelectProps extends React.SelectHTMLAttributes<HTMLSelectElement> {
  label?: string;
  error?: string;
  options: SelectOption[];
  hint?: string;
}

export const Select: React.FC<SelectProps> = ({
  label,
  error,
  options,
  hint,
  className = '',
  id,
  ...props
}) => {
  const selectId = id || (label ? label.toLowerCase().replace(/\s+/g, '-') : undefined);

  return (
    <div className={`cute-select-field ${error ? 'cute-select-field--error' : ''} ${className}`}>
      {label && (
        <label htmlFor={selectId} className="cute-select-field__label">
          {label}
        </label>
      )}
      <div className="cute-select-field__control">
        <select id={selectId} className="cute-select" {...props}>
          {options.map((opt) => (
            <option key={opt.value} value={opt.value}>
              {opt.label}
            </option>
          ))}
        </select>
        <span className="cute-select-field__arrow">▾</span>
      </div>
      {error && <p className="cute-select-field__error">⚠️ {error}</p>}
      {hint && !error && <p className="cute-select-field__hint">{hint}</p>}
    </div>
  );
};
