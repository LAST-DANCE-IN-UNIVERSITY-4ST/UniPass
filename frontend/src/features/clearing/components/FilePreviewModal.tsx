"use client"

import React, { useState, useEffect } from "react"
import { fetchEvidenceUrl, hasSignedUrlRoute } from "../../../lib/storage/evidenceUrl"
import { Modal, Button, Spin, Tag, Table } from "antd"
import {
  DownloadOutlined,
  FilePdfOutlined,
  FileExcelOutlined,
  FileWordOutlined,
  FileImageOutlined,
  FileTextOutlined,
  FileOutlined,
} from "@ant-design/icons"

export interface PreviewableFile {
  fileName: string
  fileUrl: string
  sizeBytes?: number
  mimeType?: string
  uploadedAt?: string
}

interface FilePreviewModalProps {
  open: boolean
  file: PreviewableFile | null
  onClose: () => void
}

function formatFileSize(bytes?: number | null): string {
  const b = Number(bytes)
  if (isNaN(b) || b <= 0) return "0 B"
  if (b < 1024) return `${b} B`
  if (b < 1024 * 1024) return `${(b / 1024).toFixed(1)} KB`
  return `${(b / (1024 * 1024)).toFixed(1)} MB`
}

function getFileType(fileName: string, mimeType?: string): "image" | "pdf" | "csv" | "text" | "office" | "unknown" {
  const ext = fileName.split(".").pop()?.toLowerCase() || ""
  if (["png", "jpg", "jpeg", "webp", "gif", "svg"].includes(ext) || mimeType?.startsWith("image/")) {
    return "image"
  }
  if (ext === "pdf" || mimeType === "application/pdf") {
    return "pdf"
  }
  if (ext === "csv" || mimeType === "text/csv") {
    return "csv"
  }
  if (["txt", "log", "json", "xml"].includes(ext) || mimeType?.startsWith("text/")) {
    return "text"
  }
  if (["docx", "doc", "xlsx", "xls", "pptx", "ppt"].includes(ext)) {
    return "office"
  }
  return "unknown"
}

function getFileIcon(fileName: string) {
  const ext = fileName.split(".").pop()?.toLowerCase()
  if (["png", "jpg", "jpeg", "webp"].includes(ext || "")) {
    return <FileImageOutlined className="text-purple-600 text-lg" />
  }
  if (ext === "pdf") return <FilePdfOutlined className="text-red-600 text-lg" />
  if (["xlsx", "xls", "csv"].includes(ext || "")) return <FileExcelOutlined className="text-emerald-600 text-lg" />
  if (["docx", "doc"].includes(ext || "")) return <FileWordOutlined className="text-blue-600 text-lg" />
  if (ext === "txt" || ext === "log") return <FileTextOutlined className="text-gray-600 text-lg" />
  return <FileOutlined className="text-gray-500 text-lg" />
}

/**
 * Opens the file for preview: first on the file store through a signed URL (one hop, the browser can cache it), and if that
 * cannot be had, through the API route as before (UNI-86 Q4, Q8, PLAN D8).
 */
async function fetchPreview(file: PreviewableFile, inlineUrl: string): Promise<Response> {
  if (hasSignedUrlRoute(file.fileUrl)) {
    try {
      const signedUrl = await fetchEvidenceUrl(file.fileUrl)
      const res = await fetch(signedUrl, { credentials: "omit" })
      if (res.ok) return res
    } catch {
      // fall back to the API route below
    }
  }
  const res = await fetch(inlineUrl, { credentials: "same-origin" })
  if (!res.ok) throw new Error(`HTTP error ${res.status}`)
  return res
}

export function FilePreviewModal({ open, file, onClose }: FilePreviewModalProps) {
  const [blobUrl, setBlobUrl] = useState<string | null>(null)
  const [directImageUrl, setDirectImageUrl] = useState<string | null>(null)
  const [forceBlob, setForceBlob] = useState(false)
  const [textContent, setTextContent] = useState<string | null>(null)
  const [csvData, setCsvData] = useState<{ columns: { title: string; dataIndex: string; key: string }[]; rows: Record<string, string>[] } | null>(null)
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)

  const fileType = file ? getFileType(file.fileName, file.mimeType) : "unknown"

  useEffect(() => {
    if (!open || !file) {
      setBlobUrl((prev) => {
        if (prev) URL.revokeObjectURL(prev)
        return null
      })
      setDirectImageUrl(null)
      setForceBlob(false)
      setTextContent(null)
      setCsvData(null)
      setLoading(false)
      setLoadError(null)
      return
    }

    // Office files do not need client-side fetch preview
    if (fileType === "office" || fileType === "unknown") {
      setLoading(false)
      return
    }

    setLoading(true)
    setLoadError(null)
    const inlineUrl = `${file.fileUrl}${file.fileUrl.includes("?") ? "&" : "?"}inline=true`
    let cancelled = false

    // An image is shown straight from its signed URL, so it appears while it downloads; if that fails the effect reruns
    // with forceBlob and loads it through the API route (UNI-86 Q8).
    if (fileType === "image" && !forceBlob && hasSignedUrlRoute(file.fileUrl)) {
      fetchEvidenceUrl(file.fileUrl)
        .then((signedUrl) => {
          if (cancelled) return
          setDirectImageUrl(signedUrl)
          setLoading(false)
        })
        .catch(() => {
          if (!cancelled) setForceBlob(true)
        })
      return () => {
        cancelled = true
      }
    }

    setDirectImageUrl(null)
    fetchPreview(file, inlineUrl)
      .then(async (res) => {
        if (cancelled) return

        if (fileType === "text" || fileType === "csv") {
          const text = await res.text()
          if (fileType === "csv") {
            const lines = text.trim().split("\n").map((l) => l.split(","))
            if (lines.length > 0) {
              const headers = lines[0].map((h, i) => ({
                title: h.trim().replace(/^"|"$/g, "") || `Cột ${i + 1}`,
                dataIndex: `col_${i}`,
                key: `col_${i}`,
              }))
              const dataRows = lines.slice(1, 101).map((row, rIdx) => {
                const item: Record<string, string> = { key: String(rIdx) }
                row.forEach((cell, cIdx) => {
                  item[`col_${cIdx}`] = cell.trim().replace(/^"|"$/g, "")
                })
                return item
              })
              setCsvData({ columns: headers, rows: dataRows })
            }
          }
          setTextContent(text)
        } else {
          // For image and PDF, convert to client-side Blob URL so browser NEVER triggers download
          const rawBlob = await res.blob()
          const safeMime =
            fileType === "pdf"
              ? "application/pdf"
              : file.mimeType || rawBlob.type || "image/png"
          const safeBlob = new Blob([rawBlob], { type: safeMime })
          const url = URL.createObjectURL(safeBlob)
          setBlobUrl((prev) => {
            if (prev) URL.revokeObjectURL(prev)
            return url
          })
        }
      })
      .catch(() => {
        if (!cancelled) setLoadError("Không thể tải nội dung tệp để xem trước.")
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
      setBlobUrl((prev) => {
        if (prev) URL.revokeObjectURL(prev)
        return null
      })
    }
  }, [open, file, fileType, forceBlob])

  if (!file) return null

  const handleDownload = () => {
    const downloadUrl = `${file.fileUrl}${file.fileUrl.includes("?") ? "&" : "?"}inline=false`
    const a = document.createElement("a")
    a.href = downloadUrl
    a.download = file.fileName
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
  }

  return (
    <Modal
      open={open}
      onCancel={onClose}
      width={900}
      centered
      destroyOnHidden
      title={
        <div className="flex items-center justify-between pr-8 min-w-0">
          <div className="flex items-center gap-2.5 min-w-0">
            {getFileIcon(file.fileName)}
            <span className="font-bold text-text truncate max-w-md" title={file.fileName}>
              {file.fileName}
            </span>
            {file.sizeBytes !== undefined && file.sizeBytes > 0 && (
              <Tag className="!text-[11px] !bg-gray-100 !text-gray-600 !border-gray-200">
                {formatFileSize(file.sizeBytes)}
              </Tag>
            )}
          </div>
        </div>
      }
      footer={[
        <Button key="close" onClick={onClose}>
          Đóng
        </Button>,
        <Button
          key="download"
          type="primary"
          icon={<DownloadOutlined />}
          onClick={handleDownload}
          className="!bg-primary hover:!bg-primary-dark font-semibold"
        >
          Tải xuống tệp
        </Button>,
      ]}
    >
      <div className="py-2">
        {loading && (
          <div className="flex flex-col items-center justify-center py-16">
            <Spin size="large" />
            <span className="text-xs text-text-muted mt-3">Đang mở tệp xem trước...</span>
          </div>
        )}

        {!loading && loadError && (
          <div className="p-8 text-center bg-gray-50 rounded-xl border border-border space-y-3">
            <div className="text-xs text-red-600 font-medium">{loadError}</div>
            <Button size="small" icon={<DownloadOutlined />} onClick={handleDownload}>
              Tải xuống để xem trên máy tính
            </Button>
          </div>
        )}

        {/* IMAGE PREVIEW */}
        {!loading && !loadError && fileType === "image" && (directImageUrl ?? blobUrl) && (
          <div className="flex items-center justify-center p-4 bg-gray-50 rounded-xl border border-border min-h-[300px] max-h-[70vh] overflow-auto">
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src={directImageUrl ?? blobUrl ?? undefined}
              alt={file.fileName}
              onError={() => {
                if (directImageUrl) setForceBlob(true)
                else setLoadError("Không thể tải nội dung tệp để xem trước.")
              }}
              className="max-w-full max-h-[65vh] object-contain rounded shadow-xs"
            />
          </div>
        )}

        {/* PDF PREVIEW */}
        {!loading && !loadError && fileType === "pdf" && blobUrl && (
          <div className="w-full">
            <iframe
              src={`${blobUrl}#toolbar=1`}
              className="w-full h-[68vh] rounded-xl border border-border shadow-xs"
              title={file.fileName}
            />
          </div>
        )}

        {/* CSV TABLE PREVIEW */}
        {!loading && !loadError && fileType === "csv" && (
          <div className="space-y-2">
            {csvData && csvData.columns.length > 0 ? (
              <div className="border border-border rounded-xl overflow-hidden shadow-xs">
                <Table
                  columns={csvData.columns}
                  dataSource={csvData.rows}
                  size="small"
                  pagination={{ pageSize: 10 }}
                  scroll={{ x: true, y: 400 }}
                />
              </div>
            ) : (
              <pre className="p-4 bg-gray-50 rounded-xl border border-border text-xs font-mono max-h-[65vh] overflow-auto whitespace-pre-wrap">
                {textContent || "Không thể đọc nội dung tệp CSV"}
              </pre>
            )}
          </div>
        )}

        {/* TEXT PREVIEW */}
        {!loading && !loadError && fileType === "text" && (
          <div>
            <pre className="p-4 bg-gray-50 rounded-xl border border-border text-xs font-mono max-h-[65vh] overflow-auto whitespace-pre-wrap">
              {textContent || "Không có nội dung văn bản để hiển thị"}
            </pre>
          </div>
        )}

        {/* OFFICE FILES (DOCX, XLSX, PPTX) */}
        {!loading && fileType === "office" && (
          <div className="flex flex-col items-center justify-center p-10 bg-gray-50 rounded-xl border border-dashed border-border text-center space-y-3">
            <div className="w-16 h-16 rounded-2xl bg-white border border-border flex items-center justify-center shadow-xs">
              {getFileIcon(file.fileName)}
            </div>
            <div>
              <div className="text-sm font-bold text-text">{file.fileName}</div>
              <div className="text-xs text-text-muted mt-1">
                Định dạng tài liệu văn phòng ({file.fileName.split(".").pop()?.toUpperCase()})
                {file.sizeBytes !== undefined && ` • ${formatFileSize(file.sizeBytes)}`}
              </div>
            </div>
            <p className="text-xs text-text-muted max-w-md m-0">
              Trình duyệt không hỗ trợ xem trực tiếp tài liệu Microsoft Office mà không qua bên thứ ba.
              Vui lòng bấm nút <strong>Tải xuống tệp</strong> bên dưới để mở bằng phần mềm chuyên dụng (Word/Excel) trên máy tính.
            </p>
            <Button
              type="primary"
              icon={<DownloadOutlined />}
              onClick={handleDownload}
              className="!bg-primary hover:!bg-primary-dark font-semibold mt-2"
            >
              Tải xuống để xem ({formatFileSize(file.sizeBytes)})
            </Button>
          </div>
        )}

        {/* UNKNOWN FILE TYPE */}
        {!loading && fileType === "unknown" && (
          <div className="flex flex-col items-center justify-center p-10 bg-gray-50 rounded-xl border border-dashed border-border text-center space-y-3">
            <div className="w-16 h-16 rounded-2xl bg-white border border-border flex items-center justify-center shadow-xs">
              <FileOutlined className="text-3xl text-gray-500" />
            </div>
            <div>
              <div className="text-sm font-bold text-text">{file.fileName}</div>
              <div className="text-xs text-text-muted mt-1">{formatFileSize(file.sizeBytes)}</div>
            </div>
            <p className="text-xs text-text-muted max-w-md m-0">
              Không thể xem trước loại tệp này trên trình duyệt. Vui lòng tải tệp về thiết bị.
            </p>
            <Button
              type="primary"
              icon={<DownloadOutlined />}
              onClick={handleDownload}
              className="!bg-primary hover:!bg-primary-dark font-semibold mt-2"
            >
              Tải xuống tệp
            </Button>
          </div>
        )}
      </div>
    </Modal>
  )
}
