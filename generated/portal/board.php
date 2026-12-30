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
<title>Board</title>
<link rel="stylesheet" href="style.css">
</head>
<body>
<main class="card">
<?php if ($flash !== ''): ?>
<p class="flash"><?= htmlspecialchars($flash, ENT_QUOTES, 'UTF-8') ?></p>
<?php endif; ?>
<h1>Board</h1>
<h2>Campus Portal</h2>
<p>Enter your name</p>
<p><?= htmlspecialchars((string) webflow_val('student'), ENT_QUOTES, 'UTF-8') ?></p>
<p><?= htmlspecialchars((string) webflow_val('visits'), ENT_QUOTES, 'UTF-8') ?></p>
<nav class="links">
<a href="home.php">Back</a>
</nav>
</main>
</body>
</html>
