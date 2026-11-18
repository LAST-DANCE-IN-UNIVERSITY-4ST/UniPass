"use client"

import { useCallback, useEffect, useState } from "react"
import type { StatementEvidence } from "../../../types/clearing"

function idOf(file: StatementEvidence): number {
  return file.statementEvidenceId ?? file.evidenceId
}

/**
 * The files of a statement or a decision as the person sees them: a file just uploaded appears at once from the upload answer,
 * and a deleted one disappears at once, without waiting for the whole page to be loaded again (UNI-86 Q1, upload felt slow).
 * When the page data catches up (its file list changes), the local additions and removals are dropped.
 */
export function useEvidenceList(files: StatementEvidence[]) {
  const [added, setAdded] = useState<StatementEvidence[]>([])
  const [removed, setRemoved] = useState<number[]>([])
  const filesKey = files.map(idOf).join(",")

  useEffect(() => {
    setAdded([])
    setRemoved([])
  }, [filesKey])

  const addFile = useCallback((file: StatementEvidence) => setAdded((prev) => [...prev, file]), [])
  const removeFile = useCallback((evidenceId: number) => setRemoved((prev) => [...prev, evidenceId]), [])

  const known = new Set(files.map(idOf))
  const shown = [...files, ...added.filter((file) => !known.has(idOf(file)))].filter((file) => !removed.includes(idOf(file)))
  return { files: shown, addFile, removeFile }
}
