# Opens the generated deck in PowerPoint, saves it with the TrueType fonts embedded,
# and exports one PNG per slide so the result can be compared with the HTML preview.
param(
  [Parameter(Mandatory)] [string] $InFile,
  [Parameter(Mandatory)] [string] $OutFile,
  [string] $PreviewDir
)
$ErrorActionPreference = 'Stop'
$ppSaveAsOpenXMLPresentation = 24
$msoTrue = -1
$msoFalse = 0

$app = New-Object -ComObject PowerPoint.Application
try {
  $pres = $app.Presentations.Open($InFile, $msoTrue, $msoFalse, $msoFalse)
  try {
    $pres.SaveAs($OutFile, $ppSaveAsOpenXMLPresentation, $msoTrue)
    if ($PreviewDir) {
      foreach ($slide in $pres.Slides) {
        $name = 'slide-{0:D2}.png' -f $slide.SlideIndex
        $slide.Export((Join-Path $PreviewDir $name), 'PNG', 1366, 768)
      }
    }
  } finally {
    $pres.Close()
  }
} finally {
  if ($app.Presentations.Count -eq 0) { $app.Quit() }
  [void][System.Runtime.InteropServices.Marshal]::ReleaseComObject($app)
}
