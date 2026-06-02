interface LogoProps {
  className?: string;
}

export default function Delete({ className }: LogoProps) {
  return <span className={className}>-</span>;
}
