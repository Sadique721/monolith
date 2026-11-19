$accountSid = "ACf796fc5ab17dcb19393aa3cbdfd5e03d"
$authToken  = "deb2b26bff9d09740e7d9a35a8d03155"
$base64Auth = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("${accountSid}:${authToken}"))
$headers = @{ Authorization = "Basic $base64Auth" }

$res = Invoke-RestMethod -Uri "https://api.twilio.com/2010-04-01/Accounts/$accountSid/Messages.json?PageSize=3" -Headers $headers
$res.messages | Select-Object sid, to, from, status, error_code, error_message, date_sent, body | Format-List
