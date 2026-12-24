# E-Commerce Microservices Startup Script (start-all.ps1)
# Is file ko apne "Backend" folder ke andar save karo

$rootDir = $PSScriptRoot

function Start-ServiceWindow {
    param (
        [string]$ServiceName,
        [string]$FolderName,
        [int]$WaitSeconds = 5
    )

    $servicePath = Join-Path $rootDir $FolderName

    if (-Not (Test-Path $servicePath)) {
        Write-Host "[ERROR] Folder nahi mila: $servicePath" -ForegroundColor Red
        return
    }

    Write-Host "Starting $ServiceName ($FolderName)..." -ForegroundColor Cyan

    # Nayi PowerShell window mein service run karega aur logs dikhayega
    $command = "Set-Location '$servicePath'; `$Host.UI.RawUI.WindowTitle = '$ServiceName'; mvn spring-boot:run"
    Start-Process powershell.exe -ArgumentList "-NoExit", "-Command", $command

    if ($WaitSeconds -gt 0) {
        Start-Sleep -Seconds $WaitSeconds
    }
}

Write-Host "=========================================" -ForegroundColor Green
Write-Host " Starting E-Commerce Microservices..." -ForegroundColor Green
Write-Host "=========================================" -ForegroundColor Green

# 4. API Gateway (sabse end mein)
Start-ServiceWindow -ServiceName "API Gateway" -FolderName "api-gatway" -WaitSeconds 10

# 1. Auth Service (sabse pehle)
Start-ServiceWindow -ServiceName "Auth Service" -FolderName "auth-service" -WaitSeconds 12

# 2. Core Services: User, Product, Inventory
Start-ServiceWindow -ServiceName "User Service" -FolderName "user-service" -WaitSeconds 5
Start-ServiceWindow -ServiceName "Product Service" -FolderName "product--service" -WaitSeconds 5
Start-ServiceWindow -ServiceName "Inventory Service" -FolderName "inventory-servic" -WaitSeconds 5

# 3. Order, Payment, Notification
Start-ServiceWindow -ServiceName "Order Service" -FolderName "order-service" -WaitSeconds 5
Start-ServiceWindow -ServiceName "Payment Service" -FolderName "payment-servic" -WaitSeconds 5
Start-ServiceWindow -ServiceName "Notification Service" -FolderName "notification-servic" -WaitSeconds 8

Write-Host "`nSaari 8 services start hone ke liye alag windows mein open ho gayi hain!" -ForegroundColor Green

# for start
#powershell -ExecutionPolicy Bypass -File .\start-all.ps1