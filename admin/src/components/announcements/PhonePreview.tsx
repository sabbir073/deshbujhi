/* eslint-disable @next/next/no-img-element -- small pictures from the Figma file, served as they are */

import { asset } from "@/lib/assets";
import { Icon } from "@/components/ui/Icon";

type Props = {
  title: string;
  body: string;
  /** What the main button says. */
  button: string;
  /** A message with something to do can also be put off: it gets a "পরে" under the button. */
  canWait: boolean;
  /** False shows the home screen without the pop-up, as a message looks that only goes to the inbox. */
  popup: boolean;
};

/**
 * The home screen of the app at the size of the Figma preview, with the message over it
 * the way the player sees it on the next open. The sizes are the app's own, scaled to 62%.
 */
export function PhonePreview({ title, body, button, canWait, popup }: Props) {
  return (
    <div className="flex flex-col items-center gap-2.5">
      <p className="text-[13px] leading-[18px] text-ink-2">Phone preview</p>
      <div className="relative h-[567px] w-[255px] overflow-hidden rounded-[22px] bg-canvas">
        <img src={asset("/preview/phone-status.png")} alt="" width={255} height={22} className="block" />
        <img src={asset("/preview/phone-home.png")} alt="" width={255} height={481} className="block" />
        <img src={asset("/preview/phone-nav.png")} alt="" width={255} height={50} className="block" />
        <div className="mx-auto mt-[5px] h-[3px] w-[67px] rounded-full bg-ink" />

        {popup && (
          <>
            <div className="absolute inset-0 bg-ink/50" />
            <div
              lang="bn"
              className="absolute top-[118px] left-5 flex w-[216px] flex-col items-center gap-[7px] overflow-hidden rounded-[17px] bg-surface pb-[15px] shadow-[0_10px_25px_rgba(42,27,122,0.18)]"
            >
              <div className="flex h-[93px] w-full items-center justify-center bg-[linear-gradient(157deg,#6a4bff_14%,#2a1b7a_86%)]">
                <div className="relative size-[87px]">
                  <img src={asset("/icons/mascot_book.svg")} alt="" className="absolute top-[19.4%] left-[13.78%] h-[78.1%] w-[67.63%]" />
                </div>
              </div>
              <span className="absolute top-[7px] right-[7px] flex size-[22px] items-center justify-center rounded-full bg-white/20 text-white">
                <Icon name="close" size={12.4} />
              </span>
              <div className="flex w-full flex-col items-center gap-[5px] px-[15px]">
                <p className="max-w-full text-center font-display text-[16px] leading-[21px] font-extrabold break-words text-ink">
                  {title || "শিরোনাম"}
                </p>
                <p className="line-clamp-4 w-full text-center text-[10px] leading-4 break-words text-ink-2">{body || "বার্তা"}</p>
                <span className="flex h-[35px] w-full items-center justify-center rounded-[11px] bg-primary font-display text-[10.5px] leading-[15px] font-bold text-white shadow-[0_2.5px_0_var(--color-primary-strong)]">
                  {button}
                </span>
                {canWait && (
                  <span className="flex h-[27px] items-center justify-center text-[8.7px] leading-3 font-semibold text-brand">পরে</span>
                )}
              </div>
            </div>
          </>
        )}
      </div>
      {!popup && <p className="w-[255px] text-center text-xs leading-[17px] text-ink-3">Without the pop-up the message waits in the inbox.</p>}
    </div>
  );
}
