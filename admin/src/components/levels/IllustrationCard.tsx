import { asset } from "@/lib/assets";
import Image from "next/image";

import { Card, CardTitle } from "@/components/ui/Card";
import type { Level } from "@/lib/api/content";
import { levelTopicLabels } from "@/lib/content";

/** The picture the app shows for the level. It follows the topic chosen under Details. */
export function IllustrationCard({ topic }: { topic: Level["topic"] }) {
  return (
    <Card className="flex max-w-[520px] flex-col gap-3">
      <CardTitle>Illustration</CardTitle>
      <div className="flex h-[220px] items-center justify-center rounded-control bg-canvas">
        <Image src={asset(`/topics/${topic}.svg`)} alt="" width={160} height={160} unoptimized />
      </div>
      <p className="text-[13px] leading-[18px] text-ink-2">
        {levelTopicLabels[topic]}. To use another picture, change “Topic art” under Details.
      </p>
    </Card>
  );
}
