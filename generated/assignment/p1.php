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
<title>p1</title>
<link rel="stylesheet" href="style.css">
</head>
<body>
<main class="card">
<?php if ($flash !== ''): ?>
<p class="flash"><?= htmlspecialchars($flash, ENT_QUOTES, 'UTF-8') ?></p>
<?php endif; ?>
<h1>p1</h1>
<form action="c1.php" method="post">
<label>name<br><input type="text" name="name" value="<?= htmlspecialchars((string) webflow_val('name'), ENT_QUOTES, 'UTF-8') ?>"></label>
<label>pass<br><input type="text" name="pass" value="<?= htmlspecialchars((string) webflow_val('pass'), ENT_QUOTES, 'UTF-8') ?>"></label>
<button type="submit">Send</button>
</form>
</main>
</body>
</html>
