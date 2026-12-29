# ====================================================================================================================
# execute in terminal (root folder):
# .\backend\src\test\curl\availability-rest-api.ps1 -EventId "<eventId>" -ScratchEventId "<scratchEventId>" -UserId "<userId>"
# replace <eventId>, <scratchEventId> and <userId> with values printed by AvailabilityDemoRunner
# ====================================================================================================================
param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$EventId,
    [string]$ScratchEventId,
    [string]$UserId
)

$ErrorActionPreference = "Stop"

if (-not $EventId) { $EventId = Read-Host "eventId (seeded event)" }
if (-not $ScratchEventId) { $ScratchEventId = Read-Host "scratchEventId (event without poll)" }
if (-not $UserId) { $UserId = Read-Host "userId (e.g. Dana)" }

$uuidRegex = '^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$'
foreach ($entry in @{ EventId = $EventId; ScratchEventId = $ScratchEventId; UserId = $UserId }.GetEnumerator()) {
    if ($entry.Value.Trim() -notmatch $uuidRegex) {
        Write-Error "$($entry.Key) is not a valid UUID ('$($entry.Value)'). Please provide the UUID from the console output or H2 console."
        exit 1
    }
}
$EventId = $EventId.Trim()
$ScratchEventId = $ScratchEventId.Trim()
$UserId = $UserId.Trim()
$UnknownId = "00000000-0000-0000-0000-000000000000"

$script:Passed = 0
$script:Failed = 0

function Invoke-CurlTest {
    param(
        [string]$Name,
        [string]$Method,
        [string]$Url,
        [int]$ExpectedStatus,
        [string]$Body = "",
        [string]$ContentType = "application/json",
        [string]$Accept = "application/json",
        [string]$ExpectedDetailContains = ""
    )

    $curlArgs = @("-sS", "-X", $Method, "-w", "`n%{content_type}`n%{http_code}")
    if ($Accept) {
        $curlArgs += @("-H", "Accept: $Accept")
    }

    $tempFile = $null
    try {
        if ($Body -ne "") {
            $tempFile = [System.IO.Path]::GetTempFileName()
            [System.IO.File]::WriteAllText($tempFile, $Body, (New-Object System.Text.UTF8Encoding($false)))
            $curlArgs += @("-H", "Content-Type: $ContentType", "--data-binary", "@$tempFile")
        }

        $curlArgs += $Url
        $raw = & curl.exe @curlArgs
        $lines = $raw -split "`r?`n"
        $status = [int]$lines[-1]
        $respContentType = $lines[-2].Trim()
        $responseBody = if ($lines.Length -gt 2) { ($lines[0..($lines.Length - 3)] -join "`n").Trim() } else { "" }

        $ok = ($status -eq $ExpectedStatus)
        $failReason = ""
        if (-not $ok) {
            $failReason = "expected HTTP $ExpectedStatus, got HTTP $status"
        } elseif ($Accept -eq "application/xml" -and $ExpectedStatus -lt 400 -and $respContentType -notlike "*xml*") {
            $ok = $false
            $failReason = "HTTP $status OK, but expected XML Content-Type, got '$respContentType'"
        } elseif ($ExpectedDetailContains -and ($responseBody -notlike "*$ExpectedDetailContains*")) {
            $ok = $false
            $failReason = "HTTP $status OK, but expected text '$ExpectedDetailContains' is missing"
        }

        if ($ok) {
            Write-Host "[PASS] $Name -> HTTP $status" -ForegroundColor Green
            $script:Passed++
        } else {
            Write-Host "[FAIL] $Name -> $failReason" -ForegroundColor Red
            if ($responseBody) { Write-Host "       Body: $responseBody" -ForegroundColor DarkGray }
            $script:Failed++
        }

        return $responseBody
    } finally {
        if ($tempFile -and (Test-Path $tempFile)) {
            Remove-Item $tempFile -Force
        }
    }
}

Write-Host "`n=== AvailabilityPoll REST API curl tests ($BaseUrl) ===`n" -ForegroundColor Cyan

# Clean up any leftover poll on scratchEventId from an earlier run
$preCheckRaw = & curl.exe -sS -w "`n%{http_code}" -H "Accept: application/json" "$BaseUrl/api/availability-poll/events/$ScratchEventId"
$preLines = $preCheckRaw -split "`r?`n"
if ([int]$preLines[-1] -eq 200) {
    $oldPollId = (($preLines[0..($preLines.Length - 2)] -join "`n") | ConvertFrom-Json).id
    if ($oldPollId) {
        $null = & curl.exe -sS -X DELETE "$BaseUrl/api/availability-poll/$oldPollId"
        Write-Host "[INFO] Cleaned up leftover poll on scratchEventId ($oldPollId)" -ForegroundColor Yellow
    }
}

# ==========================================================
# 1. GET POLL
# ==========================================================
Write-Host "--- 1. GET Poll ---" -ForegroundColor Yellow
$pollJson = Invoke-CurlTest -Name "GET poll for existing event" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/events/$EventId" -ExpectedStatus 200

if (-not $pollJson -or $script:Failed -gt 0) {
    Write-Error "Initial GET poll request failed - aborting because pollId is required."
    exit 1
}

$poll = $pollJson | ConvertFrom-Json
$pollId = $poll.id
$pollDateId = $poll.pollDates[0].id
Write-Host "       -> pollId=$pollId, pollDateId=$pollDateId" -ForegroundColor DarkGray

$null = Invoke-CurlTest -Name "GET poll for non-existing event -> 404" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/events/$UnknownId" -ExpectedStatus 404 `
    -ExpectedDetailContains "AvailabilityPoll of event not found"

$null = Invoke-CurlTest -Name "GET poll without eventId -> 405" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/events" -ExpectedStatus 405

$null = Invoke-CurlTest -Name "GET poll with invalid UUID -> 400" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/events/not-a-uuid" -ExpectedStatus 400

# ==========================================================
# 2. POLL CREATION (error cases + happy path)
# ==========================================================
Write-Host "`n--- 2. POST Create Poll ---" -ForegroundColor Yellow
$validCreateBody = @'
{
  "startTime": "09:00",
  "endTime": "13:00",
  "timeZoneId": "Europe/Berlin",
  "pollDates": [
    { "day": "2026-12-10" },
    { "day": "2026-12-11" }
  ]
}
'@

$null = Invoke-CurlTest -Name "POST poll again for existing event -> 409" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$EventId" -ExpectedStatus 409 -Body $validCreateBody `
    -ExpectedDetailContains "already has a poll"

$null = Invoke-CurlTest -Name "POST poll for non-existing event -> 404" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$UnknownId" -ExpectedStatus 404 -Body $validCreateBody `
    -ExpectedDetailContains "Event not found"

$null = Invoke-CurlTest -Name "POST invalid: startTime > endTime -> 400" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 400 `
    -ExpectedDetailContains "Start time must be before end time" `
    -Body '{"startTime":"13:00","endTime":"09:00","timeZoneId":"Europe/Berlin","pollDates":[{"day":"2026-12-10"}]}'

$null = Invoke-CurlTest -Name "POST invalid: startTime == endTime -> 400" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 400 `
    -ExpectedDetailContains "Start time must be before end time" `
    -Body '{"startTime":"10:00","endTime":"10:00","timeZoneId":"Europe/Berlin","pollDates":[{"day":"2026-12-10"}]}'

$null = Invoke-CurlTest -Name "POST invalid: not on 30-minute grid -> 400" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 400 `
    -ExpectedDetailContains "30-minute grid" `
    -Body '{"startTime":"09:15","endTime":"13:00","timeZoneId":"Europe/Berlin","pollDates":[{"day":"2026-12-10"}]}'

$null = Invoke-CurlTest -Name "POST invalid: invalid timeZoneId -> 400" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 400 `
    -ExpectedDetailContains "Invalid time zone" `
    -Body '{"startTime":"09:00","endTime":"13:00","timeZoneId":"Mars/Olympus","pollDates":[{"day":"2026-12-10"}]}'

$null = Invoke-CurlTest -Name "POST invalid: missing timeZoneId -> 400" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 400 `
    -ExpectedDetailContains "Time zone is missing" `
    -Body '{"startTime":"09:00","endTime":"13:00","pollDates":[{"day":"2026-12-10"}]}'

$null = Invoke-CurlTest -Name "POST invalid: empty pollDates [] -> 400" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 400 `
    -ExpectedDetailContains "at least one day" `
    -Body '{"startTime":"09:00","endTime":"13:00","timeZoneId":"Europe/Berlin","pollDates":[]}'

$null = Invoke-CurlTest -Name "POST invalid: pollDates null -> 400" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 400 `
    -ExpectedDetailContains "must not be null" `
    -Body '{"startTime":"09:00","endTime":"13:00","timeZoneId":"Europe/Berlin","pollDates":null}'

$null = Invoke-CurlTest -Name "POST invalid: pollDates entry with day=null -> 400" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 400 `
    -ExpectedDetailContains "at least one day" `
    -Body '{"startTime":"09:00","endTime":"13:00","timeZoneId":"Europe/Berlin","pollDates":[{"day":null}]}'

$scratchJson = Invoke-CurlTest -Name "POST valid poll on scratchEvent -> 201" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 201 -Body $validCreateBody

$scratchPoll = $scratchJson | ConvertFrom-Json
$scratchPollId = $scratchPoll.id
$scratchPollDateId = $scratchPoll.pollDates[0].id
Write-Host "       -> scratchPollId=$scratchPollId" -ForegroundColor DarkGray

# ==========================================================
# 3. UPDATE POLL
# ==========================================================
Write-Host "`n--- 3. PUT Update Poll ---" -ForegroundColor Yellow

# Add a mark first so we can verify mark trimming when narrowing the window
$scratchMarkBody = @"
[{"id":"$scratchPollDateId","availabilityMarks":[{"startTime":"09:00","endTime":"13:00"}]}]
"@
$null = Invoke-CurlTest -Name "PUT setup mark on scratchPoll (09:00-13:00)" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$scratchPollId/users/$UserId/marks" -ExpectedStatus 200 -Body $scratchMarkBody

$updateBody = @'
{
  "startTime": "10:00",
  "endTime": "12:00",
  "pollDates": [
    { "day": "2026-12-10" },
    { "day": "2026-12-12" }
  ]
}
'@
$updatedJson = Invoke-CurlTest -Name "PUT valid update (window 10:00-12:00 + new day) -> 200" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$scratchPollId" -ExpectedStatus 200 -Body $updateBody

$updatedPoll = $updatedJson | ConvertFrom-Json
$trimmedMark = $updatedPoll.pollDates[0].availabilityMarks[0]
if ($trimmedMark -and $trimmedMark.startTime -match '^10:00(:00)?$' -and $trimmedMark.endTime -match '^12:00(:00)?$') {
    Write-Host "[PASS] Mark trimmed to 10:00-12:00 on poll update" -ForegroundColor Green
    $script:Passed++
} else {
    Write-Host "[FAIL] Unexpected mark trimming result: $($trimmedMark | ConvertTo-Json -Compress)" -ForegroundColor Red
    $script:Failed++
}

$null = Invoke-CurlTest -Name "PUT update with unknown pollId -> 404" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$UnknownId" -ExpectedStatus 404 -Body $updateBody `
    -ExpectedDetailContains "AvailabilityPoll not found"

$null = Invoke-CurlTest -Name "PUT update invalid: startTime > endTime -> 400" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$scratchPollId" -ExpectedStatus 400 `
    -ExpectedDetailContains "Start time must be before end time" `
    -Body '{"startTime":"12:00","endTime":"10:00","pollDates":[{"day":"2026-12-10"}]}'

$null = Invoke-CurlTest -Name "PUT update invalid: not on 30-minute grid -> 400" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$scratchPollId" -ExpectedStatus 400 `
    -ExpectedDetailContains "30-minute grid" `
    -Body '{"startTime":"09:15","endTime":"12:00","pollDates":[{"day":"2026-12-10"}]}'

$null = Invoke-CurlTest -Name "PUT update invalid: empty pollDates [] -> 400" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$scratchPollId" -ExpectedStatus 400 `
    -ExpectedDetailContains "at least one day" `
    -Body '{"startTime":"10:00","endTime":"12:00","pollDates":[]}'

# ==========================================================
# 4. DELETE POLL
# ==========================================================
Write-Host "`n--- 4. DELETE Poll ---" -ForegroundColor Yellow
$null = Invoke-CurlTest -Name "DELETE existing scratchPoll -> 204" -Method "DELETE" `
    -Url "$BaseUrl/api/availability-poll/$scratchPollId" -ExpectedStatus 204 -Accept ""

$null = Invoke-CurlTest -Name "DELETE non-existing poll (second attempt) -> 404" -Method "DELETE" `
    -Url "$BaseUrl/api/availability-poll/$scratchPollId" -ExpectedStatus 404 `
    -ExpectedDetailContains "AvailabilityPoll not found"

$null = Invoke-CurlTest -Name "GET deleted poll -> 404" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 404

# ==========================================================
# 5. GROUP MARKS
# ==========================================================
Write-Host "`n--- 5. GET Group Marks ---" -ForegroundColor Yellow
$null = Invoke-CurlTest -Name "GET group marks for existing poll -> 200" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/$pollId/groupMarks" -ExpectedStatus 200

$null = Invoke-CurlTest -Name "GET group marks for non-existing poll -> 404" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/$UnknownId/groupMarks" -ExpectedStatus 404 `
    -ExpectedDetailContains "AvailabilityPoll not found"

# ==========================================================
# 6. USER MARKS (GET & PUT)
# ==========================================================
Write-Host "`n--- 6. User Marks (GET & PUT) ---" -ForegroundColor Yellow
$null = Invoke-CurlTest -Name "GET user marks for existing poll & user -> 200" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UserId/marks" -ExpectedStatus 200

$null = Invoke-CurlTest -Name "GET user marks for non-existing poll -> 404" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/$UnknownId/users/$UserId/marks" -ExpectedStatus 404 `
    -ExpectedDetailContains "AvailabilityPoll not found"

$null = Invoke-CurlTest -Name "GET user marks for non-existing user -> 404" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UnknownId/marks" -ExpectedStatus 404 `
    -ExpectedDetailContains "User not found"

$mergeMarksBody = @"
[
  {
    "id": "$pollDateId",
    "availabilityMarks": [
      { "startTime": "10:00", "endTime": "11:00" },
      { "startTime": "10:30", "endTime": "12:00" }
    ]
  }
]
"@
$mergedJson = Invoke-CurlTest -Name "PUT user marks valid (merge overlapping ranges) -> 200" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UserId/marks" -ExpectedStatus 200 -Body $mergeMarksBody

$mergedDays = $mergedJson | ConvertFrom-Json
if ($mergedDays[0].availabilityMarks.Count -eq 1 -and $mergedDays[0].availabilityMarks[0].startTime -match '^10:00(:00)?$' -and $mergedDays[0].availabilityMarks[0].endTime -match '^12:00(:00)?$') {
    Write-Host "[PASS] Overlapping marks merged into 10:00-12:00" -ForegroundColor Green
    $script:Passed++
} else {
    Write-Host "[FAIL] Unexpected merge result: $mergedJson" -ForegroundColor Red
    $script:Failed++
}

$null = Invoke-CurlTest -Name "PUT user marks clear [] -> 200" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UserId/marks" -ExpectedStatus 200 -Body "[]"

$null = Invoke-CurlTest -Name "PUT user marks for non-existing poll -> 404" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$UnknownId/users/$UserId/marks" -ExpectedStatus 404 -Body "[]" `
    -ExpectedDetailContains "AvailabilityPoll not found"

$null = Invoke-CurlTest -Name "PUT user marks for non-existing user -> 404" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UnknownId/marks" -ExpectedStatus 404 -Body "[]" `
    -ExpectedDetailContains "User not found"

$null = Invoke-CurlTest -Name "PUT user marks invalid: missing pollDate id -> 400" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UserId/marks" -ExpectedStatus 400 `
    -ExpectedDetailContains "needs its id" -Body '[{"availabilityMarks":[]}]'

$null = Invoke-CurlTest -Name "PUT user marks invalid: unknown pollDate id -> 404" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UserId/marks" -ExpectedStatus 404 `
    -ExpectedDetailContains "PollDate not found" -Body "[{`"id`":`"$UnknownId`",`"availabilityMarks`":[]}]"

$null = Invoke-CurlTest -Name "PUT user marks invalid: duplicate pollDate id -> 400" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UserId/marks" -ExpectedStatus 400 `
    -ExpectedDetailContains "given twice" `
    -Body "[{`"id`":`"$pollDateId`",`"availabilityMarks`":[]},{`"id`":`"$pollDateId`",`"availabilityMarks`":[]}]"

$null = Invoke-CurlTest -Name "PUT user marks invalid: startTime >= endTime -> 400" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UserId/marks" -ExpectedStatus 400 `
    -ExpectedDetailContains "start time before its end time" `
    -Body "[{`"id`":`"$pollDateId`",`"availabilityMarks`":[{`"startTime`":`"11:00`",`"endTime`":`"10:00`"}]}]"

$null = Invoke-CurlTest -Name "PUT user marks invalid: not on 30-minute grid -> 400" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UserId/marks" -ExpectedStatus 400 `
    -ExpectedDetailContains "30-minute grid" `
    -Body "[{`"id`":`"$pollDateId`",`"availabilityMarks`":[{`"startTime`":`"10:15`",`"endTime`":`"10:45`"}]}]"

$null = Invoke-CurlTest -Name "PUT user marks invalid: outside poll time window -> 400" -Method "PUT" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UserId/marks" -ExpectedStatus 400 `
    -ExpectedDetailContains "outside of the poll" `
    -Body "[{`"id`":`"$pollDateId`",`"availabilityMarks`":[{`"startTime`":`"08:00`",`"endTime`":`"08:30`"}]}]"

# ==========================================================
# 7. SUGGESTIONS
# ==========================================================
Write-Host "`n--- 7. GET Suggestions ---" -ForegroundColor Yellow
$null = Invoke-CurlTest -Name "GET suggestions for existing poll (max=3) -> 200" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/$pollId/suggestions?max=3" -ExpectedStatus 200

$null = Invoke-CurlTest -Name "GET suggestions for non-existing poll -> 404" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/$UnknownId/suggestions" -ExpectedStatus 404 `
    -ExpectedDetailContains "AvailabilityPoll not found"

$null = Invoke-CurlTest -Name "GET suggestions with max=0 -> 400" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/$pollId/suggestions?max=0" -ExpectedStatus 400 `
    -ExpectedDetailContains "at least 1"

# ==========================================================
# 8. XML CONTENT NEGOTIATION (PRODUCE & CONSUME)
# ==========================================================
Write-Host "`n--- 8. XML Support (produces & consumes) ---" -ForegroundColor Yellow
$null = Invoke-CurlTest -Name "GET poll as XML -> 200" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/events/$EventId" -ExpectedStatus 200 -Accept "application/xml"

$null = Invoke-CurlTest -Name "GET group marks as XML -> 200" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/$pollId/groupMarks" -ExpectedStatus 200 -Accept "application/xml"

$null = Invoke-CurlTest -Name "GET user marks as XML -> 200" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/$pollId/users/$UserId/marks" -ExpectedStatus 200 -Accept "application/xml"

$null = Invoke-CurlTest -Name "GET suggestions as XML -> 200" -Method "GET" `
    -Url "$BaseUrl/api/availability-poll/$pollId/suggestions" -ExpectedStatus 200 -Accept "application/xml"

$createXmlBody = @'
<AvailabilityPollDto>
  <startTime>09:00</startTime>
  <endTime>12:00</endTime>
  <timeZoneId>Europe/Berlin</timeZoneId>
  <pollDates>
    <pollDates><day>2026-12-15</day></pollDates>
  </pollDates>
</AvailabilityPollDto>
'@
$scratchXml = Invoke-CurlTest -Name "POST create scratch poll (XML) -> 201" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 201 `
    -Body $createXmlBody -ContentType "application/xml" -Accept "application/xml"

$xmlDoc = [xml]$scratchXml
$xmlPollId = $xmlDoc.DocumentElement.id
$xmlPollDateNode = $xmlDoc.SelectSingleNode("//pollDates//id")
$xmlPollDateId = if ($xmlPollDateNode) { $xmlPollDateNode.InnerText } else { $null }
if ($xmlPollId) {
    $updateXmlBody = @'
<AvailabilityPollDto>
  <startTime>10:00</startTime>
  <endTime>12:00</endTime>
  <pollDates>
    <pollDates><day>2026-12-15</day></pollDates>
    <pollDates><day>2026-12-16</day></pollDates>
  </pollDates>
</AvailabilityPollDto>
'@
    $null = Invoke-CurlTest -Name "PUT update scratch poll (XML) -> 200" -Method "PUT" `
        -Url "$BaseUrl/api/availability-poll/$xmlPollId" -ExpectedStatus 200 `
        -Body $updateXmlBody -ContentType "application/xml" -Accept "application/xml"

    if ($xmlPollDateId) {
        $marksXmlBody = @"
<List>
  <item>
    <id>$xmlPollDateId</id>
    <availabilityMarks>
      <item>
        <startTime>10:00</startTime>
        <endTime>11:00</endTime>
      </item>
    </availabilityMarks>
  </item>
</List>
"@
        $null = Invoke-CurlTest -Name "PUT user marks (XML) -> 200" -Method "PUT" `
            -Url "$BaseUrl/api/availability-poll/$xmlPollId/users/$UserId/marks" -ExpectedStatus 200 `
            -Body $marksXmlBody -ContentType "application/xml" -Accept "application/xml"

        $null = Invoke-CurlTest -Name "PUT clear user marks (XML) -> 200" -Method "PUT" `
            -Url "$BaseUrl/api/availability-poll/$xmlPollId/users/$UserId/marks" -ExpectedStatus 200 `
            -Body "<List/>" -ContentType "application/xml" -Accept "application/xml"
    }

    $null = Invoke-CurlTest -Name "DELETE XML scratch poll -> 204" -Method "DELETE" `
        -Url "$BaseUrl/api/availability-poll/$xmlPollId" -ExpectedStatus 204 -Accept ""
} else {
    Write-Host "[FAIL] Could not extract root <id> from XML response: $scratchXml" -ForegroundColor Red
    $script:Failed++
}

$null = Invoke-CurlTest -Name "POST unsupported Content-Type text/plain -> 415" -Method "POST" `
    -Url "$BaseUrl/api/availability-poll/events/$ScratchEventId" -ExpectedStatus 415 `
    -Body "plain text" -ContentType "text/plain" -Accept "application/json"

Write-Host "`n=== Summary: $script:Passed passed, $script:Failed failed ===" -ForegroundColor Cyan
if ($script:Failed -gt 0) { exit 1 }
