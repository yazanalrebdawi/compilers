<?php
require_once __DIR__ . '/helpers.php';
webflow_boot();
webflow_seed([]);
if (array_key_exists('name', $_POST)) {
    webflow_set('name', $_POST['name']);
}
if (webflow_valid(webflow_val('name'), webflow_post('pass'))) {
    webflow_go('p2.php');
} else {
    webflow_flash('Invalid login');
    webflow_go('p1.php');
}
webflow_go('p1.php');
