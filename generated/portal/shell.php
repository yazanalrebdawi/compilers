<?php
require_once __DIR__ . '/helpers.php';
webflow_boot();
webflow_seed(['visits' => 0]);
$flash = webflow_take_flash();
?>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>Portal</title>
<link rel="stylesheet" href="style.css">
</head>
<body>
<main class="card">
<?php if ($flash !== ''): ?>
<p class="flash"><?= htmlspecialchars($flash, ENT_QUOTES, 'UTF-8') ?></p>
<?php endif; ?>
<h1>Portal</h1>
<h2>Campus Portal</h2>
</main>
</body>
</html>
