import clsx from "clsx";

import { initial } from "@/lib/format";

const tones = {
  gold: "bg-gold-soft text-gold-strong",
  primary: "bg-primary-soft text-brand",
  success: "bg-success-soft text-success-strong",
  info: "bg-info-soft text-info",
  neutral: "bg-surface-muted text-ink-2",
};

export type AvatarTone = keyof typeof tones;

type Props = {
  name: string;
  tone?: AvatarTone;
  size?: 28 | 32 | 72;
  /** The avatar of a player: an uploaded photo takes the place of the letter. */
  picture?: string;
};

/** Where the photo of a player is served, or undefined when the player shows a drawn picture. */
export function photoUrl(avatar: string | undefined): string | undefined {
  return avatar?.startsWith("photo/") ? `/v1/photos/${avatar.slice("photo/".length)}` : undefined;
}

const sizes = { 28: "size-7 text-xs", 32: "size-8 text-[13px]", 72: "size-[72px] text-2xl" };

/** A round badge with the photo of a player, or with the first letter of a name. */
export function Avatar({ name, tone = "neutral", size = 32, picture }: Props) {
  const photo = photoUrl(picture);
  if (photo) {
    // eslint-disable-next-line @next/next/no-img-element -- the API already serves it small
    return <img src={photo} alt="" className={clsx("shrink-0 rounded-full object-cover", sizes[size])} />;
  }
  return (
    <span
      aria-hidden
      className={clsx(
        "inline-flex shrink-0 items-center justify-center rounded-full font-semibold",
        sizes[size],
        tones[tone],
      )}
    >
      {initial(name)}
    </span>
  );
}
