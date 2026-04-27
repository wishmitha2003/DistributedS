$ErrorActionPreference = "Stop"

$zkDir = "apache-zookeeper-3.8.4-bin"
$tarFile = "zk.tar.gz"

if (-not (Test-Path $zkDir)) {
    Write-Host "Downloading ZooKeeper..."
    Invoke-WebRequest -Uri "https://archive.apache.org/dist/zookeeper/zookeeper-3.8.4/apache-zookeeper-3.8.4-bin.tar.gz" -OutFile $tarFile
    
    Write-Host "Extracting ZooKeeper..."
    tar -xf $tarFile
    
    Remove-Item $tarFile
}

$confDir = Join-Path $zkDir "conf"
$sampleConf = Join-Path $confDir "zoo_sample.cfg"
$realConf = Join-Path $confDir "zoo.cfg"

if (-not (Test-Path $realConf)) {
    Write-Host "Configuring ZooKeeper..."
    Copy-Item $sampleConf $realConf
}

Write-Host "Starting ZooKeeper Server in a new window..."
$binDir = Join-Path $zkDir "bin"
$cmd = Join-Path $binDir "zkServer.cmd"

Start-Process -FilePath "cmd.exe" -ArgumentList "/c", $cmd -WorkingDirectory $binDir
Write-Host "ZooKeeper is starting! Once the new window shows it is bound to port 2181, you can run .\run-3-nodes.ps1"
