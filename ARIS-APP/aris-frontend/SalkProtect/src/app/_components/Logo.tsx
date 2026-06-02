interface LogoProps {
  className?: string;
}

export default function Logo({ className }: LogoProps) {
  return (
    // eslint-disable-next-line @next/next/no-img-element
    <img src="/logo.svg" alt="Logo" className={className} />
  );
}
