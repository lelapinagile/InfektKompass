interface LogoProps {
  className?: string;
}

export default function Close({ className }: LogoProps) {
  return <span className={className}>x</span>;
}
