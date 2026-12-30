<?php
require_once __DIR__ . '/helpers.php';
webflow_boot();
webflow_seed([]);
if (array_key_exists('name', $_POST)) {
    webflow_set('name', $_POST['name']);
}
if (array_key_exists('pass', $_POST)) {
    webflow_set('pass', $_POST['pass']);
}
if (webflow_valid(webflow_val('name'), webflow_val('pass'))) {
    webflow_go('p2.php');
} else {
    webflow_flash('Invalid login');
    webflow_go('p1.php');
}
webflow_go('p1.php');
