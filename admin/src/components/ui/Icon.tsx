import { asset } from "@/lib/assets";
import clsx from "clsx";
import type { CSSProperties } from "react";

type Props = {
  /** The file name in public/icons, without ".svg". */
  name: string;
  size?: number;
  className?: string;
};

/** An icon from the Figma file, drawn in the colour of the text around it. */
export function Icon({ name, size = 18, className }: Props) {
  const style = { "--icon": `url(${asset(`/icons/${name}.svg`)})`, width: size, height: size } as CSSProperties;
  return <span aria-hidden className={clsx("icon", className)} style={style} />;
}
