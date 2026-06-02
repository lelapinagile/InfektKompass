interface LogoProps {
  className?: string;
}

export default function Add({ className }: LogoProps) {
  return <span className={className}>+</span>;
}
