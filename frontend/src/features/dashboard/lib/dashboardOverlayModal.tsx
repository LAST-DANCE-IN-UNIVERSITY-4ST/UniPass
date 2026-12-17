"use client"

import { Modal } from "antd"
import type { ModalProps } from "antd"

/** Shared enter/leave names; styles in `globals.css`. */
export const dashboardModalMotion = {
  transitionName: "dashboard-modal-zoom",
  maskTransitionName: "dashboard-modal-fade",
} as const

/** Centered staff-stats modal with smooth open/close (overview drill, export, stops, exceptions). */
export function DashboardModal(props: ModalProps) {
  return (
    <Modal centered maskClosable destroyOnHidden {...dashboardModalMotion} {...props} />
  )
}