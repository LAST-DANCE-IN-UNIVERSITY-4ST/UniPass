"use client"

import React, { useState } from "react"
import { PaperClipOutlined } from "@ant-design/icons"
import type { StatementEvidence } from "../../../types/clearing"
import { apiBasePath } from "../../../lib/api/apiClient"
import { FilePreviewModal, type PreviewableFile } from "../../clearing/components/FilePreviewModal"
import { FileItemRow } from "../../clearing/components/FileItemRow"
import { EVIDENCE_MAX_FILES, EVIDENCE_MAX_MB } from "../../clearing/lib/evidenceLimits"

interface StatementEvidenceSectionProps {
  statementId: string
  evidenceFiles: StatementEvidence[]
  isDraft: boolean
}

/**
 * The evidence files of a statement, to read, preview and download. Files are added or removed only inside the confirm and the
 * dispute pop-ups (StatementEvidencePicker), not here. Source: UNI-98 Q21; UNI-73 SPECS B11, B12, B13.
 */
export function StatementEvidenceSection({ statementId, evidenceFiles, isDraft }: StatementEvidenceSectionProps) {
  const [previewFile, setPreviewFile] = useState<PreviewableFile | null>(null)

  return (
    <div className="bg-surface rounded-xl border border-border p-4 shadow-sm space-y-3">
      <div>
        <h3 className="text-sm font-bold text-text m-0 flex items-center gap-1.5">
          <PaperClipOutlined />
          <span>Tài liệu &amp; Bằng chứng đối soát</span>
          <span className="text-xs text-text-muted font-normal">
            ({evidenceFiles.length}/{EVIDENCE_MAX_FILES} tệp)
          </span>
        </h3>
        <p className="text-[11px] text-text-muted mt-0.5 m-0">
          Hỗ trợ định dạng PDF, DOCX, XLSX, CSV, PNG, JPG (Tối đa {EVIDENCE_MAX_MB} MB/tệp).
          {isDraft && " Đính kèm tệp trong cửa sổ Xác nhận hoặc Từ chối; từ chối bắt buộc có ít nhất 1 tệp."}
        </p>
      </div>

      {evidenceFiles.length === 0 ? (
        <div className="p-4 bg-surface-muted/40 rounded-lg text-center text-xs text-text-muted border border-dashed border-border">
          Chưa có tệp bằng chứng nào được đính kèm.
        </div>
      ) : (
        <div className="flex flex-col gap-2 w-full">
          {evidenceFiles.map((f, idx) => {
            const fId = f.statementEvidenceId ?? f.evidenceId ?? `ev-${idx}`
            const fSize = f.sizeBytes ?? f.fileSizeBytes
            const fileUrl = `${apiBasePath()}/operator-statements/${statementId}/evidence/${fId}/download`

            return (
              <FileItemRow
                key={fId}
                fileName={f.fileName}
                fileUrl={fileUrl}
                sizeBytes={fSize}
                mimeType={f.mimeType ?? f.contentType}
                uploadedAt={f.uploadedAt}
                onPreview={(file) => setPreviewFile(file)}
                canDelete={false}
                compact={false}
              />
            )
          })}
        </div>
      )}

      <FilePreviewModal open={Boolean(previewFile)} file={previewFile} onClose={() => setPreviewFile(null)} />
    </div>
  )
}
