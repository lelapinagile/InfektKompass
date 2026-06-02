interface LogoProps {
  className?: string;
}

export default function Name({ className }: LogoProps) {
  return <span className={className}>#</span>;
}
