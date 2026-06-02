interface LogoProps {
  className?: string;
}

export default function Filter({ className }: LogoProps) {
  return <span className={className}>=</span>;
}
