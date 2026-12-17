"use client"

import React from "react"
import { Tooltip, Button, Popconfirm } from "antd"
import {
  FilePdfOutlined,
  FileImageOutlined,
  FileExcelOutlined,
  FileWordOutlined,
  FileZipOutlined,
  FileTextOutlined,
  EyeOutlined,
  DownloadOutlined,
  DeleteOutlined,
} from "@ant-design/icons"
import { formatFileSize, formatDateTime } from "../lib/clearingFormat"
import type { PreviewableFile } from "./FilePreviewModal"

export function getFileIcon(fileName: string, className = "text-base") {
  const ext = fileName.split(".").pop()?.toLowerCase()
  if (ext === "pdf") return <FilePdfOutlined className={`text-red-500 ${className}`} />
  if (
    ext === "png" ||
    ext === "jpg" ||
    ext === "jpeg" ||
    ext === "webp" ||
    ext === "gif" ||
    ext === "svg"
  )
    return <FileImageOutlined className={`text-purple-600 ${className}`} />
  if (ext === "xlsx" || ext === "xls" || ext === "csv")
    return <FileExcelOutlined className={`text-emerald-600 ${className}`} />
  if (ext === "docx" || ext === "doc")
    return <FileWordOutlined className={`text-blue-600 ${className}`} />
  if (ext === "zip" || ext === "rar" || ext === "7z" || ext === "tar" || ext === "gz")
    return <FileZipOutlined className={`text-amber-600 ${className}`} />
  return <FileTextOutlined className={`text-slate-500 ${className}`} />
}

export interface FileItemRowProps {
  fileName: string
  fileUrl: string
  sizeBytes?: number | null
  uploadedAt?: string | null
  mimeType?: string | null
  onPreview?: (file: PreviewableFile) => void
  onDelete?: () => void
  canDelete?: boolean
  compact?: boolean
}

export function FileItemRow({
  fileName,
  fileUrl,
  sizeBytes,
  uploadedAt,
  mimeType,
  onPreview,
  onDelete,
  canDelete = false,
  compact = false,
}: FileItemRowProps) {
  const previewObj: PreviewableFile = {
    fileName,
    fileUrl,
    sizeBytes: sizeBytes ?? undefined,
    mimeType: mimeType ?? undefined,
    uploadedAt: uploadedAt ?? undefined,
  }

  return (
    <div className="w-full flex items-center justify-between gap-2 px-2.5 py-1.5 rounded-lg border border-border/80 bg-surface hover:border-primary/50 hover:bg-surface-muted/30 transition-all">
      <div className="flex items-center gap-2.5 min-w-0 flex-1">
        <div className="flex-shrink-0 flex items-center justify-center w-7 h-7 rounded-md bg-surface-muted">
          {getFileIcon(fileName, "text-base")}
        </div>
        <div className="min-w-0 flex-1">
          <button
            type="button"
            onClick={() => onPreview?.(previewObj)}
            className="text-xs font-semibold text-text hover:text-primary truncate block text-left bg-transparent border-none p-0 cursor-pointer w-full"
            title={fileName}
          >
            {fileName}
          </button>
          {!compact && (sizeBytes || uploadedAt) ? (
            <div className="text-[11px] text-text-muted mt-0.5 truncate">
              {sizeBytes ? formatFileSize(sizeBytes) : ""}
              {sizeBytes && uploadedAt ? " • " : ""}
              {uploadedAt ? formatDateTime(uploadedAt) : ""}
            </div>
          ) : null}
        </div>
      </div>

      <div className="flex items-center gap-1 flex-shrink-0">
        {onPreview && (
          <Tooltip title="Xem trước tệp">
            <Button
              type="text"
              size="small"
              shape="circle"
              icon={<EyeOutlined className="text-primary text-xs" />}
              onClick={() => onPreview(previewObj)}
              className="hover:!bg-emerald-50 !w-7 !h-7"
            />
          </Tooltip>
        )}
        <Tooltip title="Tải xuống tệp">
          <a
            href={fileUrl}
            target="_blank"
            rel="noreferrer"
            download={fileName}
            className="inline-flex items-center justify-center w-7 h-7 rounded-full text-text-muted hover:text-primary hover:bg-emerald-50 transition-colors"
          >
            <DownloadOutlined className="text-xs" />
          </a>
        </Tooltip>
        {canDelete && onDelete && (
          <Popconfirm
            title="Xóa tệp đính kèm này?"
            okText="Xóa"
            cancelText="Hủy"
            okButtonProps={{ danger: true }}
            onConfirm={onDelete}
          >
            <Tooltip title="Xóa tệp">
              <Button
                type="text"
                size="small"
                shape="circle"
                danger
                icon={<DeleteOutlined className="text-xs" />}
                className="hover:!bg-red-50 !w-7 !h-7"
              />
            </Tooltip>
          </Popconfirm>
        )}
      </div>
    </div>
  )
}

