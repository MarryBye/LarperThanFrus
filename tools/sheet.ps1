# powershell tools/sheet.ps1 out.png cols a.png b.png ... : pictures side by side
param([string]$out,[int]$cols,[Parameter(ValueFromRemainingArguments)][string[]]$f)
Add-Type -A System.Drawing
$w=800;$h=450;$rows=[math]::Ceiling($f.Count/$cols);$b=New-Object Drawing.Bitmap ($w*$cols),($h*$rows);$g=[Drawing.Graphics]::FromImage($b);$g.InterpolationMode='HighQualityBicubic'
for($i=0;$i -lt $f.Count;$i++){$m=[Drawing.Image]::FromFile($f[$i]);$g.DrawImage($m,($i%$cols)*$w,[math]::Floor($i/$cols)*$h,$w,$h);$m.Dispose()}
$b.Save($out);$g.Dispose()
