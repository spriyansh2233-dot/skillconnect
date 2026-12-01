export function AlertBanner({ type = 'info', title, message, onDismiss }) {
  if (!message) {
    return null;
  }

  return (
    <div
      className={`sc-alert sc-alert-${type}`}
      role={type === 'error' ? 'alert' : 'status'}
      aria-live={type === 'error' ? 'assertive' : 'polite'}
    >
      <div className="sc-alert-content">
        {title && <strong className="sc-alert-title">{title}</strong>}
        <p className="sc-alert-message">{message}</p>
      </div>
      {onDismiss && (
        <button
          type="button"
          className="sc-alert-dismiss"
          onClick={onDismiss}
          aria-label="Dismiss notification"
        >
          ×
        </button>
      )}
    </div>
  );
}

export default AlertBanner;
