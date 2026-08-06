import { getInitials, avatarColor } from '../utils/helpers';

const SIZES = {
  xs: 'w-6 h-6 text-[10px]',
  sm: 'w-8 h-8 text-xs',
  md: 'w-10 h-10 text-sm',
  lg: 'w-14 h-14 text-lg',
};

const Avatar = ({ name = '?', src, size = 'sm', online }) => {
  return (
    <div className="relative inline-block flex-shrink-0">
      {src ? (
        <img
          src={src}
          alt={name}
          className={`${SIZES[size]} rounded-full object-cover border border-slate-200`}
        />
      ) : (
        <div
          className={`${SIZES[size]} ${avatarColor(
            name
          )} rounded-full flex items-center justify-center text-white font-semibold`}
        >
          {getInitials(name)}
        </div>
      )}
      {online !== undefined && (
        <span
          className={`absolute bottom-0 right-0 w-2.5 h-2.5 rounded-full border-2 border-white ${
            online ? 'bg-green-500' : 'bg-slate-300'
          }`}
        />
      )}
    </div>
  );
};

export default Avatar;
