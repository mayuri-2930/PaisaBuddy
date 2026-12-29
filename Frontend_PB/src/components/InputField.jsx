// src/components/InputField.jsx
import React from 'react';

const InputField = ({ label, type = 'text', value, onChange, placeholder, error, icon: Icon, required = false, min, step, disabled = false }) => {
  return (
    <div className="mb-4">
      {label && (
        <label className="mb-1 block text-sm font-medium text-navy-700 dark:text-lavender-100">
          {label} {required && <span className="text-garnet-500">*</span>}
        </label>
      )}
      <div className="relative">
        {Icon && <Icon className="absolute left-3 top-1/2 -translate-y-1/2 text-umber-400 dark:text-violet-300/50" size={18} />}
        <input
          type={type}
          value={value}
          onChange={onChange}
          placeholder={placeholder}
          min={min}
          step={step}
          disabled={disabled}
          className={`w-full rounded-xl border px-4 py-2.5 text-navy-700 transition focus:border-transparent focus:outline-none focus:ring-2 focus:ring-violet-200 dark:text-lavender-100 dark:placeholder:text-violet-300/30 dark:focus:ring-violet-800 ${
            error
              ? 'border-garnet-300 bg-blush-50 dark:border-garnet-700/60 dark:bg-garnet-900/10'
              : 'border-violet-200 bg-white/90 dark:border-violet-900/30 dark:bg-[#161229]/80'
          } ${Icon ? 'pl-10' : ''}`}
        />
      </div>
      {error && <p className="text-xs text-garnet-500 mt-1">{error}</p>}
    </div>
  );
};

export default InputField;
