const Loader = ({ full = false, size = 'md' }) => {
  const dims = size === 'sm' ? 'w-5 h-5' : size === 'lg' ? 'w-12 h-12' : 'w-8 h-8';
  const spinner = (
    <div
      className={`${dims} animate-spin rounded-full border-4 border-primary-200 border-t-primary-600`}
    />
  );

  if (full) {
    return (
      <div className="flex items-center justify-center h-64 w-full">
        {spinner}
      </div>
    );
  }
  return spinner;
};

export default Loader;
