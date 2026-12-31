<?php
require_once __DIR__ . '/helpers.php';
webflow_boot();
webflow_seed([]);
$flash = webflow_take_flash();
?>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>p2</title>
<link rel="stylesheet" href="style.css">
</head>
<body>
<main class="card">
<?php if ($flash !== ''): ?>
<p class="flash"><?= htmlspecialchars($flash, ENT_QUOTES, 'UTF-8') ?></p>
<?php endif; ?>
<h1>p2</h1>
<p>Welcome</p>
<p><?= htmlspecialchars((string) webflow_val('name'), ENT_QUOTES, 'UTF-8') ?></p>
</main>
</body>
</html>
