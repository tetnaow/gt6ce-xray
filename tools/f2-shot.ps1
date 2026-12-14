param([string]$TitleMatch = "Minecraft NeoForge* 1.21.1")

Add-Type @'
using System;
using System.Text;
using System.Runtime.InteropServices;
public class W32c {
  [DllImport("user32.dll")] public static extern bool EnumWindows(EnumWindowsProc cb, IntPtr l);
  public delegate bool EnumWindowsProc(IntPtr hWnd, IntPtr lParam);
  [DllImport("user32.dll", CharSet=CharSet.Unicode)] public static extern int GetWindowTextW(IntPtr hWnd, StringBuilder sb, int n);
  [DllImport("user32.dll")] public static extern bool IsWindowVisible(IntPtr hWnd);
  [DllImport("user32.dll")] public static extern bool PostMessageW(IntPtr hWnd, uint msg, IntPtr wParam, IntPtr lParam);
  public static IntPtr Find(string needle) {
    IntPtr found = IntPtr.Zero;
    EnumWindows((h, l) => {
      if (!IsWindowVisible(h)) return true;
      var t = new StringBuilder(512); GetWindowTextW(h, t, 512);
      if (t.ToString().StartsWith(needle, StringComparison.OrdinalIgnoreCase)) { found = h; return false; }
      return true;
    }, IntPtr.Zero);
    return found;
  }
}
'@

$hwnd = [W32c]::Find($TitleMatch)
if ($hwnd -eq [IntPtr]::Zero) { Write-Error "window not found"; exit 1 }

$VK_F2 = 0x71
$WM_KEYDOWN = 0x0100
$WM_KEYUP = 0x0101
[void][W32c]::PostMessageW($hwnd, $WM_KEYDOWN, [IntPtr]$VK_F2, [IntPtr]0)
Start-Sleep -Milliseconds 120
[void][W32c]::PostMessageW($hwnd, $WM_KEYUP, [IntPtr]$VK_F2, [IntPtr]0)
Start-Sleep -Milliseconds 1200
Write-Output "F2 sent to $hwnd"
