<?php
require_once __DIR__ . '/helpers.php';
webflow_boot();
$allowedRoles = ['user'];
webflow_require_roles($allowedRoles, 'login.php');
webflow_seed([]);
$flash = webflow_take_flash();
?>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>User</title>
<link rel="stylesheet" href="style.css">
</head>
<body>
<main class="card">
<?php if ($flash !== ''): ?>
<p class="flash"><?= htmlspecialchars($flash, ENT_QUOTES, 'UTF-8') ?></p>
<?php endif; ?>
<h1>User</h1>
<p>User area</p>
<p><?= htmlspecialchars((string) webflow_val('name'), ENT_QUOTES, 'UTF-8') ?></p>
<nav class="links">
<a href="logout.php?to=login">Logout</a>
</nav>
</main>
</body>
</html>
