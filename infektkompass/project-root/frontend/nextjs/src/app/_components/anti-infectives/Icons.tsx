import React from "react";

type IconProps = React.HTMLAttributes<HTMLSpanElement>;

export const IconActiveIngredient = (props: IconProps) => (
  <span {...props}>AI</span>
);

export const IconPreparation = (props: IconProps) => (
  <span {...props}>P</span>
);

export const IconRoute = (props: IconProps) => (
  <span {...props}>R</span>
);

export const IconDose = (props: IconProps) => (
  <span {...props}>D</span>
);

export const IconAdjustment = (props: IconProps) => (
  <span {...props}>E</span>
);

export const IconHighDose = (props: IconProps) => (
  <span {...props}>!</span>
);