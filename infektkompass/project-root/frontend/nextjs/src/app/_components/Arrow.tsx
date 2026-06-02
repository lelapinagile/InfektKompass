interface Props {
  className?: string;
}

export default function Edit({ className }: Props) {
  return <span className={className}>{">"}</span>;
}
