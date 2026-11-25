"use client"

import { Modal } from "antd"
import type { JourneyModelCard } from "../../../types/aiModel"
import { algorithmName } from "../lib/labels"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { OverviewTab } from "./OverviewTab"

type VersionDetailModalProps = { card: JourneyModelCard | null; onClose: () => void }

/** The detail of one version: the same figures and bars as the overview tab, for the version that was chosen. UNI-91 SPECS 1.44. */
export function VersionDetailModal({ card, onClose }: VersionDetailModalProps) {
  const { t } = useTranslation()
  return (
    <Modal
      open={card !== null}
      onCancel={onClose}
      footer={null}
      width="min(900px, calc(100vw - 24px))"
      title={card ? card.label || `${card.modelVersion} · ${algorithmName(card.algorithm, t)}` : ""}
    >
      {card ? (
        <div className="flex flex-col gap-3">
          {card.description ? <p className="m-0 text-sm text-text-muted">{card.description}</p> : null}
          <OverviewTab card={card} />
        </div>
      ) : null}
    </Modal>
  )
}
